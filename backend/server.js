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
 const owner=(req.get("x-polydub-owner")||"").trim();
 if(owner.length<32)return res.status(401).json({error:"missing_owner"});
 const id=crypto.randomUUID(),callbackToken=crypto.randomBytes(32).toString("hex");
 await pool.query("INSERT INTO vbee_jobs(id,callback_token,owner_hash,status) VALUES($1,$2,$3,'REGISTERED')",[id,callbackToken,hash(owner)]);
 res.status(201).json({jobId:id,status:"REGISTERED",webhookUrl:`${base}/v1/vbee/callback/${id}/${callbackToken}`});
});

app.post("/v1/vbee/jobs/:id/submitted",async(req,res)=>{
 const owner=(req.get("x-polydub-owner")||"").trim();
 if(owner.length<32)return res.status(401).json({error:"missing_owner"});
 const requestId=String(req.body?.requestId||"").trim();
 const result=await pool.query("UPDATE vbee_jobs SET request_id=$3,status='PROCESSING',updated_at=now() WHERE id=$1 AND owner_hash=$2",[req.params.id,hash(owner),requestId||null]);
 if(!result.rowCount)return res.status(404).json({error:"job_not_found"});
 res.json({ok:true,status:"PROCESSING"});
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
