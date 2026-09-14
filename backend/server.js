import crypto from "node:crypto";
import express from "express";
import pg from "pg";

const {Pool}=pg;
const app=express();
app.disable("x-powered-by");
app.use(express.json({limit:"2mb"}));
const databaseSsl=process.env.DATABASE_SSL==="true";
const pool=new Pool({connectionString:process.env.DATABASE_URL,ssl:databaseSsl?{rejectUnauthorized:false}:false});
const base=process.env.PUBLIC_BASE_URL;
if(!base) throw new Error("PUBLIC_BASE_URL is required");

await pool.query(`CREATE TABLE IF NOT EXISTS vbee_jobs(
 id uuid PRIMARY KEY, callback_token text NOT NULL, owner_hash text NOT NULL,
 request_id text, status text NOT NULL, audio_url text, error text,
 created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now()
)`);

const hash=v=>crypto.createHash("sha256").update(v).digest("hex");
const bearer=req=>{
 const value=req.get("authorization")||"";
 if(!value.startsWith("Bearer ")) return "";
 return value.slice(7).trim();
};
app.get("/health",(_,res)=>res.json({ok:true,service:"polydub-vbee"}));

app.post("/v1/vbee/jobs",async(req,res)=>{
 const userToken=bearer(req),appId=(req.get("app-id")||"").trim(),owner=(req.get("x-polydub-owner")||"").trim();
 if(!userToken||!appId||owner.length<32)return res.status(401).json({error:"missing_credentials"});
 const {text,voiceCode,outputFormat="mp3",bitrate=128,speed=1,sampleRate=48000,emphasisIntensity,clientPause}=req.body||{};
 if(typeof text!=="string"||!text.trim()||text.length>100000||typeof voiceCode!=="string"||!voiceCode)return res.status(400).json({error:"invalid_request"});
 const id=crypto.randomUUID(),callbackToken=crypto.randomBytes(32).toString("hex");
 await pool.query("INSERT INTO vbee_jobs(id,callback_token,owner_hash,status) VALUES($1,$2,$3,'CREATING')",[id,callbackToken,hash(owner)]);
 const body={text:text.trim(),voiceCode,mode:"async",webhookUrl:`${base}/v1/vbee/callback/${id}/${callbackToken}`,outputFormat,bitrate,speed,sampleRate};
 if(Number.isInteger(emphasisIntensity))body.emphasisIntensity=emphasisIntensity;
 if(clientPause&&typeof clientPause==="object")body.clientPause=clientPause;
 try{
  const upstream=await fetch("https://api.vbee.vn/v1/tts",{method:"POST",headers:{"content-type":"application/json","authorization":`Bearer ${userToken}`,"app-id":appId},body:JSON.stringify(body)});
  const raw=await upstream.text();let data;try{data=JSON.parse(raw)}catch{data={error:raw.slice(0,500)}}
  if(!upstream.ok){await pool.query("UPDATE vbee_jobs SET status='FAILED',error=$2,updated_at=now() WHERE id=$1",[id,JSON.stringify(data)]);return res.status(upstream.status).json(data)}
  const requestId=data.requestId||data.request_id||null;
  await pool.query("UPDATE vbee_jobs SET request_id=$2,status=$3,updated_at=now() WHERE id=$1",[id,requestId,data.status||"PROCESSING"]);
  res.status(202).json({jobId:id,requestId,status:data.status||"PROCESSING"});
 }catch(e){await pool.query("UPDATE vbee_jobs SET status='FAILED',error=$2,updated_at=now() WHERE id=$1",[id,String(e)]);res.status(502).json({error:"vbee_unavailable"});}
});

app.post("/v1/vbee/callback/:id/:token",async(req,res)=>{
 const payload=req.body?.result?.payload||req.body?.payload||req.body||{};
 const status=payload.status||req.body?.status||"UNKNOWN";
 const audio=payload.audio_link||payload.audioUrl||req.body?.audio_link||null;
 const result=await pool.query("UPDATE vbee_jobs SET status=$3,audio_url=$4,error=$5,updated_at=now() WHERE id=$1 AND callback_token=$2",[req.params.id,req.params.token,status,audio,payload.error_message||null]);
 if(!result.rowCount)return res.status(404).json({error:"job_not_found"});
 res.json({ok:true});
});

app.get("/v1/vbee/jobs/:id",async(req,res)=>{
 const owner=(req.get("x-polydub-owner")||"").trim();
 if(owner.length<32)return res.status(401).json({error:"missing_owner"});
 const q=await pool.query("SELECT id,request_id,status,audio_url,error,created_at,updated_at FROM vbee_jobs WHERE id=$1 AND owner_hash=$2",[req.params.id,hash(owner)]);
 if(!q.rowCount)return res.status(404).json({error:"job_not_found"});
 res.json(q.rows[0]);
});

const port=Number(process.env.PORT||3000);
app.listen(port,()=>console.log(`PolyDub backend listening on ${port}`));
