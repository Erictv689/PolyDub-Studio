package com.moon.polydub;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int PICK_VIDEO = 41;
    private static final int IMPORT_SUBTITLE = 42;
    private static final int PICK_ELEVEN_SAMPLES=43,PICK_AZURE_CONSENT=44,PICK_AZURE_TRAINING=45;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ArrayList<Segment> segments = new ArrayList<>();
    private final SecureKeyStore secure = new SecureKeyStore();
    private final ElevenProfileStore profileStore = new ElevenProfileStore();
    private final AzureProfileStore azureStore = new AzureProfileStore();
    private final AzureUsageStore azureUsage = new AzureUsageStore();
    private final VbeeProfileStore vbeeStore=new VbeeProfileStore();
    private final VbeeUsageStore vbeeUsage=new VbeeUsageStore();
    private LinearLayout root, timeline;
    private TextView status, sourceLabel;
    private ProgressBar progress;
    private Spinner language, originalAudio, ttsProvider, outputProvider,voiceCountry,voiceGender;
    private Spinner elevenProfile, elevenVoice, elevenModel;
    private EditText elevenProfileName, elevenKeyInput;
    private SeekBar elevenSpeed, elevenStability, elevenSimilarity, elevenStyle;
    private CheckBox elevenBoost;
    private TextView elevenAccount, elevenTotalCredits;
    private boolean creatingNewProfile;
    private final Map<String,Integer> remainingCredits = new HashMap<>();
    private final ArrayList<ElevenLabsClient.Voice> elevenVoices = new ArrayList<>();
    private final ArrayList<ElevenLabsClient.Voice> allElevenVoices=new ArrayList<>();
    private final ArrayList<Uri> elevenSampleUris=new ArrayList<>();
    private EditText elevenCloneName,voiceCatalogFilter,azureProjectId,azureConsentId,azurePersonalVoiceId,azurePersonalVoiceName,azureTalentName,azureCompanyName,azureVoiceLocale;
    private TextView elevenCloneFiles,azurePersonalFiles;
    private CheckBox elevenRemoveNoise;
    private Uri azureConsentUri,azureTrainingUri;
    private final ArrayList<ElevenProfileStore.Profile> elevenProfiles = new ArrayList<>();
    private final String[] elevenModelIds = {"eleven_flash_v2_5", "eleven_turbo_v2_5", "eleven_multilingual_v2"};
    private Spinner azureProfile,azureRegion,azureVoice,azureStyle;
    private EditText azureProfileName,azureKeyInput,azureQuotaInput;
    private SeekBar azureSpeed,azurePitch,azureVolume,azureStyleDegree;
    private TextView azureAccount,azureTotalUsage,outputProviderSummary;
    private Button mp4Button,mp3Button;
    private LinearLayout elevenOptions,azureOptions,vbeeOptions,voiceFilterOptions;
    private Spinner vbeeProfile,vbeeVoice,vbeeBitrate,vbeeSampleRate;
    private EditText vbeeProfileName,vbeeAppId,vbeeToken,vbeeQuotaInput;
    private SeekBar vbeeSpeed;
    private TextView vbeeAccount,vbeeTotalUsage;
    private boolean creatingVbeeProfile;
    private final ArrayList<VbeeProfileStore.Profile> vbeeProfiles=new ArrayList<>();
    private final ArrayList<VbeeClient.Voice> vbeeVoices=new ArrayList<>();
    private final ArrayList<VbeeClient.Voice> allVbeeVoices=new ArrayList<>();
    private boolean creatingAzureProfile;
    private final ArrayList<AzureProfileStore.Profile> azureProfiles=new ArrayList<>();
    private final ArrayList<AzureSpeechClient.Voice> azureVoices=new ArrayList<>();
    private final ArrayList<AzureSpeechClient.Voice> allAzureVoices=new ArrayList<>();
    private final String[] azureRegions={"southeastasia","eastasia","japaneast","koreacentral","australiaeast","eastus","eastus2","westus","westus2","westus3","centralus","northeurope","westeurope","uksouth","francecentral","germanywestcentral","swedencentral","centralindia","canadacentral","brazilsouth"};
    private CheckBox burnSubs;
    private Uri videoUri;
    private File cachedVideo;
    private String[] languageNames = {"Tiếng Việt", "English", "中文", "日本語", "한국어", "ไทย", "Français", "Español", "Deutsch", "Italiano", "Português", "Bahasa Indonesia"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(5,6,7));
        showEditor();
    }

    private void showEditor() {
        ScrollView scroll = new ScrollView(this);
        root = column(20); root.setPadding(dp(18), dp(18), dp(18), dp(40));
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(18),dp(18)+insets.getSystemWindowInsetTop(),dp(18),dp(40)+insets.getSystemWindowInsetBottom());return insets;});
        scroll.addView(root); setContentView(scroll);

        TextView brand = text("POLYDUB STUDIO", 20, 0xFF3298E8); brand.setTypeface(Typeface.DEFAULT_BOLD); root.addView(brand);
        TextView title = text("Dịch & thuyết minh video bằng AI", 22, Color.WHITE); title.setTypeface(Typeface.DEFAULT_BOLD); title.setPadding(0,dp(8),0,dp(4)); title.setMaxLines(2); root.addView(title);
        root.addView(text("Tạo phụ đề có timeline, dịch tự nhiên, nhiều giọng đọc và xuất MP4 ngay trên điện thoại.", 15, 0xFFB8B1CA));

        LinearLayout source = panel(); source.addView(sectionTitle("1  Video nguồn"));
        sourceLabel = text("Chưa chọn video", 14, 0xFFB8B1CA); source.addView(sourceLabel);
        Button pick = primary("Chọn video từ điện thoại"); pick.setOnClickListener(v -> pickVideo()); source.addView(pick); root.addView(source);

        LinearLayout ai = panel(); ai.addView(sectionTitle("2  Thiết lập dự án"));
        language = spinner(languageNames); ai.addView(labeled("Ngôn ngữ đầu ra", language));
        ai.addView(text("Chọn dịch vụ giọng đọc rồi nhập SRT/TXT đã có ở phần Timeline.",13,0xFF9B93AD));root.addView(ai);

        LinearLayout multi=panel();multi.addView(sectionTitle("3  Tùy chọn Multi-Profile"));
        ttsProvider=spinner(new String[]{"ElevenLabs","Microsoft Azure Speech","Vbee AIVoice"});multi.addView(labeled("Chọn nhà cung cấp",ttsProvider));
        multi.addView(text("Chỉ cài đặt của nhà cung cấp đang chọn được hiển thị bên dưới.",13,0xFF9B93AD));
        voiceFilterOptions=column(8);voiceFilterOptions.addView(sectionTitle("TÙY CHỌN VOICE"));voiceCountry=spinner(new String[]{"Tất cả quốc gia"});voiceFilterOptions.addView(labeled("Quốc gia / vùng giọng",voiceCountry));voiceGender=spinner(new String[]{"Tất cả giới tính","Nữ","Nam"});voiceFilterOptions.addView(labeled("Giới tính",voiceGender));
        voiceCatalogFilter=edit("Tìm theo tên voice, ngôn ngữ hoặc vùng giọng…");voiceFilterOptions.addView(voiceCatalogFilter);Button applyVoiceFilter=secondary("Chọn tên voice");Button clearVoiceFilter=secondary("Xóa tùy chỉnh");voiceFilterOptions.addView(applyVoiceFilter);voiceFilterOptions.addView(clearVoiceFilter);Button syncNow=primary("↻ Đồng bộ ngay với tài khoản");voiceFilterOptions.addView(syncNow);applyVoiceFilter.setOnClickListener(v->filterCurrentVoices());clearVoiceFilter.setOnClickListener(v->{voiceCatalogFilter.setText("");voiceCountry.setSelection(0);voiceGender.setSelection(0);filterCurrentVoices();});syncNow.setOnClickListener(v->syncCurrentProvider());voiceCountry.setOnItemSelectedListener(filterListener());voiceGender.setOnItemSelectedListener(filterListener());
        LinearLayout eleven = column(10);elevenOptions=eleven; eleven.addView(gradientTitle("ELEVENLABS",0xFF9E9E9E,0xFF9E9E9E,0xFFFFFFFF));
        elevenProfile = spinner(new String[]{"Chưa có hồ sơ"}); eleven.addView(labeled("Hồ sơ tài khoản đang dùng",elevenProfile));
        Button addProfile=secondary("+ Thêm hồ sơ mới"); eleven.addView(addProfile);
        elevenTotalCredits=text("Tổng credits: chưa cập nhật",14,0xFF3298E8);elevenTotalCredits.setTypeface(Typeface.DEFAULT_BOLD);elevenTotalCredits.setPadding(dp(4),dp(8),dp(4),dp(2));eleven.addView(elevenTotalCredits);
        Button refreshCredits=secondary("Cập nhật tổng credits");eleven.addView(refreshCredits);
        elevenProfileName=edit("Tên hồ sơ, ví dụ: Moon 1");eleven.addView(elevenProfileName);
        elevenKeyInput = edit("ElevenLabs API key của tài khoản này"); elevenKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD); eleven.addView(elevenKeyInput);
        LinearLayout profileButtons=new LinearLayout(this);profileButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button saveProfile=primary("Lưu hồ sơ");Button deleteProfile=secondary("Xóa hồ sơ");profileButtons.addView(saveProfile,weight());profileButtons.addView(deleteProfile,weight());eleven.addView(profileButtons);
        Button connectEleven = primary("Dùng hồ sơ này & tải thư viện giọng"); eleven.addView(connectEleven);
        elevenAccount = text("Chưa kết nối",12,0xFF9B93AD); eleven.addView(elevenAccount);
        elevenVoice = spinner(new String[]{"Kết nối để tải danh sách voice"}); eleven.addView(labeled("Voice / Voice ID",elevenVoice));
        elevenVoice.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){updateExportProviderSummary();}public void onNothingSelected(AdapterView<?> p){}});
        elevenModel = spinner(new String[]{"Flash v2.5 – tiết kiệm 50%", "Turbo v2.5", "Multilingual v2 – giàu cảm xúc"}); eleven.addView(labeled("Model",elevenModel));
        elevenSpeed = setting(eleven,"Speed",70,120,100);
        elevenStability = setting(eleven,"Stability",0,100,50);
        elevenSimilarity = setting(eleven,"Similarity",0,100,75);
        elevenStyle = setting(eleven,"Style exaggeration",0,100,0);
        elevenBoost = new CheckBox(this); elevenBoost.setText("Speaker Boost"); elevenBoost.setTextColor(Color.WHITE); elevenBoost.setChecked(true); eleven.addView(elevenBoost);
        eleven.addView(sectionTitle("Tạo Voice Clone trong tài khoản"));eleven.addView(text("Chỉ tải giọng của chính bạn hoặc giọng đã được chủ sở hữu cho phép.",12,0xFFFFB74D));elevenCloneName=edit("Tên voice mới");eleven.addView(elevenCloneName);Button pickElevenSamples=secondary("Chọn một hoặc nhiều file mẫu giọng");eleven.addView(pickElevenSamples);elevenCloneFiles=text("Chưa chọn file",12,0xFF9B93AD);eleven.addView(elevenCloneFiles);elevenRemoveNoise=new CheckBox(this);elevenRemoveNoise.setText("Giảm tiếng ồn nền");elevenRemoveNoise.setTextColor(Color.WHITE);eleven.addView(elevenRemoveNoise);Button createElevenClone=primary("Tạo & đồng bộ Voice Clone");eleven.addView(createElevenClone);pickElevenSamples.setOnClickListener(v->pickAudio(PICK_ELEVEN_SAMPLES,true));createElevenClone.setOnClickListener(v->createElevenVoice());
        saveProfile.setOnClickListener(v->saveElevenProfile());deleteProfile.setOnClickListener(v->deleteElevenProfile());
        addProfile.setOnClickListener(v->startNewProfile());
        refreshCredits.setOnClickListener(v->refreshAllCredits());
        connectEleven.setOnClickListener(v -> connectActiveEleven());
        multi.addView(eleven);
        initializeProfiles();

        LinearLayout azure=column(10);azureOptions=azure;azure.addView(gradientTitle("AZURE SPEECH",0xFF2196F3,0xFF2196F3,0xFF8E44AD));
        azureProfile=spinner(new String[]{"Chưa có hồ sơ"});azure.addView(labeled("Hồ sơ Azure đang dùng",azureProfile));
        Button addAzure=secondary("+ Thêm hồ sơ Azure mới");azure.addView(addAzure);
        azureTotalUsage=text("Azure tháng này: chưa cập nhật",14,0xFF3298E8);azureTotalUsage.setTypeface(Typeface.DEFAULT_BOLD);azureTotalUsage.setPadding(dp(4),dp(8),dp(4),dp(2));azure.addView(azureTotalUsage);
        Button refreshAzureUsage=secondary("Cập nhật tổng ký tự Azure");azure.addView(refreshAzureUsage);
        azureProfileName=edit("Tên hồ sơ, ví dụ: Azure VN");azure.addView(azureProfileName);
        azureKeyInput=edit("Azure Speech Key");azureKeyInput.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);azure.addView(azureKeyInput);
        azureRegion=spinner(azureRegions);azure.addView(labeled("Region của Speech resource",azureRegion));
        azureQuotaInput=edit("Hạn mức ký tự/tháng, ví dụ: 500000");azureQuotaInput.setInputType(InputType.TYPE_CLASS_NUMBER);azure.addView(azureQuotaInput);
        LinearLayout azureButtons=new LinearLayout(this);azureButtons.setOrientation(LinearLayout.HORIZONTAL);Button saveAzure=primary("Lưu hồ sơ");Button deleteAzure=secondary("Xóa hồ sơ");azureButtons.addView(saveAzure,weight());azureButtons.addView(deleteAzure,weight());azure.addView(azureButtons);
        Button connectAzure=primary("Dùng hồ sơ này & tải thư viện giọng");azure.addView(connectAzure);
        azureAccount=text("Chưa kết nối",12,0xFF9B93AD);azure.addView(azureAccount);
        azureVoice=spinner(new String[]{"Kết nối để tải danh sách voice"});azure.addView(labeled("Voice / Model family",azureVoice));
        azureStyle=spinner(new String[]{"Mặc định"});azure.addView(labeled("Speaking Style (tùy voice)",azureStyle));
        azureSpeed=setting(azure,"Speed",50,200,100);
        azurePitch=settingRaw(azure,"Pitch",-50,50,0,"%");
        azureVolume=settingRaw(azure,"Volume",0,100,100,"%");
        azureStyleDegree=setting(azure,"Style degree",1,200,100);
        azure.addView(sectionTitle("Tạo Azure Personal Voice"));azure.addView(text("Yêu cầu Microsoft cấp quyền Personal Voice và bắt buộc có bản ghi xác nhận đồng ý.",12,0xFFFFB74D));azureProjectId=edit("Project ID");azure.addView(azureProjectId);azureConsentId=edit("Consent ID");azure.addView(azureConsentId);azurePersonalVoiceId=edit("Personal Voice ID");azure.addView(azurePersonalVoiceId);azurePersonalVoiceName=edit("Tên voice hiển thị");azure.addView(azurePersonalVoiceName);azureTalentName=edit("Tên người sở hữu giọng");azure.addView(azureTalentName);azureCompanyName=edit("Tên cá nhân/công ty trong lời đồng ý");azure.addView(azureCompanyName);azureVoiceLocale=edit("Locale, ví dụ: vi-VN");azureVoiceLocale.setText("vi-VN");azure.addView(azureVoiceLocale);Button pickConsent=secondary("Chọn bản ghi lời xác nhận đồng ý");Button pickTraining=secondary("Chọn file mẫu giọng 5–90 giây");azure.addView(pickConsent);azure.addView(pickTraining);azurePersonalFiles=text("Chưa chọn đủ 2 file",12,0xFF9B93AD);azure.addView(azurePersonalFiles);Button createAzureVoice=primary("Tạo & đồng bộ Azure Personal Voice");azure.addView(createAzureVoice);pickConsent.setOnClickListener(v->pickAudio(PICK_AZURE_CONSENT,false));pickTraining.setOnClickListener(v->pickAudio(PICK_AZURE_TRAINING,false));createAzureVoice.setOnClickListener(v->createAzurePersonalVoice());
        addAzure.setOnClickListener(v->startNewAzureProfile());saveAzure.setOnClickListener(v->saveAzureProfile());deleteAzure.setOnClickListener(v->deleteAzureProfile());connectAzure.setOnClickListener(v->connectActiveAzure());refreshAzureUsage.setOnClickListener(v->refreshAzureUsage());
        azureVoice.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){refreshAzureStyles();updateExportProviderSummary();}public void onNothingSelected(AdapterView<?> p){}});
        multi.addView(azure);initializeAzureProfiles();

        LinearLayout vbee=column(10);vbeeOptions=vbee;vbee.addView(gradientTitle("VBEE AIVOICE",0xFFFFB300,0xFFFFB300,0xFF0757C8));
        vbeeProfile=spinner(new String[]{"Chưa có hồ sơ"});vbee.addView(labeled("Hồ sơ Vbee đang dùng",vbeeProfile));Button addVbee=secondary("+ Thêm hồ sơ Vbee mới");vbee.addView(addVbee);
        vbeeTotalUsage=text("Vbee tháng này: chưa cập nhật",14,0xFF3298E8);vbeeTotalUsage.setTypeface(Typeface.DEFAULT_BOLD);vbeeTotalUsage.setPadding(dp(4),dp(8),dp(4),dp(2));vbee.addView(vbeeTotalUsage);Button refreshVbee=secondary("Cập nhật tổng điểm Vbee");vbee.addView(refreshVbee);
        vbeeProfileName=edit("Tên hồ sơ, ví dụ: Vbee VN");vbee.addView(vbeeProfileName);vbeeAppId=edit("Vbee App ID");vbee.addView(vbeeAppId);vbeeToken=edit("Vbee Bearer Token");vbeeToken.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);vbee.addView(vbeeToken);vbeeQuotaInput=edit("Hạn mức điểm, ví dụ: 100000");vbeeQuotaInput.setInputType(InputType.TYPE_CLASS_NUMBER);vbee.addView(vbeeQuotaInput);
        LinearLayout vbButtons=new LinearLayout(this);vbButtons.setOrientation(LinearLayout.HORIZONTAL);Button saveVbee=primary("Lưu hồ sơ");Button deleteVbee=secondary("Xóa hồ sơ");vbButtons.addView(saveVbee,weight());vbButtons.addView(deleteVbee,weight());vbee.addView(vbButtons);Button connectVbee=primary("Dùng hồ sơ này & tải thư viện giọng");vbee.addView(connectVbee);vbeeAccount=text("Chưa kết nối",12,0xFF9B93AD);vbee.addView(vbeeAccount);
        vbeeVoice=spinner(new String[]{"Kết nối để tải danh sách voice"});vbee.addView(labeled("Voice / hệ số điểm",vbeeVoice));vbeeSpeed=setting(vbee,"Speed",25,190,100);vbeeBitrate=spinner(new String[]{"128 kbps","64 kbps","32 kbps","16 kbps","8 kbps"});vbee.addView(labeled("Bitrate MP3",vbeeBitrate));vbeeSampleRate=spinner(new String[]{"48000 Hz","44100 Hz","32000 Hz","24000 Hz","22050 Hz","16000 Hz","8000 Hz"});vbee.addView(labeled("Sample rate",vbeeSampleRate));
        vbee.addView(text("Upload Personal Voice: Vbee chưa công bố endpoint này trong API public. Tính năng sẽ chỉ được bật khi Vbee cung cấp API chính thức cho tài khoản.",12,0xFFFFB74D));
        addVbee.setOnClickListener(v->startNewVbeeProfile());saveVbee.setOnClickListener(v->saveVbeeProfile());deleteVbee.setOnClickListener(v->deleteVbeeProfile());connectVbee.setOnClickListener(v->connectActiveVbee());refreshVbee.setOnClickListener(v->refreshVbeeUsage());vbeeVoice.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?>p,View v,int pos,long id){updateExportProviderSummary();}public void onNothingSelected(AdapterView<?>p){}});
        multi.addView(vbee);root.addView(multi);initializeVbeeProfiles();
        ttsProvider.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(outputProvider!=null&&outputProvider.getSelectedItemPosition()!=pos)outputProvider.setSelection(pos);updateProviderPanels();updateVoiceFacets();updateExportProviderSummary();}public void onNothingSelected(AdapterView<?> p){}});updateProviderPanels();

        LinearLayout edit = panel(); edit.addView(sectionTitle("4  Timeline & nội dung"));
        edit.addView(text("Có thể sửa thời gian, câu gốc, câu dịch và giọng đọc cho từng đoạn.", 13, 0xFF9B93AD));
        Button importSub = secondary("Nhập SRT hoặc TXT"); importSub.setOnClickListener(v -> importSubtitle()); edit.addView(importSub);
        timeline = column(10); edit.addView(timeline); root.addView(edit);

        LinearLayout output = panel(); output.addView(sectionTitle("5  Xuất thành phẩm"));
        outputProvider=spinner(new String[]{"ElevenLabs","Microsoft Azure Speech","Vbee AIVoice"});output.addView(labeled("Dịch vụ thuyết minh sẽ sử dụng",outputProvider));
        outputProviderSummary=text("Đang dùng: chưa chọn hồ sơ/voice",13,0xFF3298E8);outputProviderSummary.setTypeface(Typeface.DEFAULT_BOLD);outputProviderSummary.setPadding(dp(4),dp(8),dp(4),dp(8));output.addView(outputProviderSummary);
        outputProvider.setSelection(ttsProvider.getSelectedItemPosition());outputProvider.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(ttsProvider.getSelectedItemPosition()!=pos)ttsProvider.setSelection(pos);updateExportProviderSummary();}public void onNothingSelected(AdapterView<?> p){}});
        originalAudio = spinner(new String[]{"Giữ âm gốc 100%", "Giảm âm gốc còn 35%", "Tắt âm gốc"}); output.addView(labeled("Âm thanh gốc", originalAudio));
        burnSubs = new CheckBox(this); burnSubs.setText("Gắn cứng phụ đề vào video"); burnSubs.setTextColor(Color.WHITE); burnSubs.setChecked(true); output.addView(burnSubs);
        mp4Button = primary("Tạo bằng ElevenLabs & xuất MP4"); mp4Button.setOnClickListener(v -> render()); output.addView(mp4Button);
        mp3Button = secondary("Tạo bằng ElevenLabs & nối MP3"); mp3Button.setOnClickListener(v -> exportJoinedMp3()); output.addView(mp3Button);
        LinearLayout fileButtons = new LinearLayout(this); fileButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button srt = secondary("Xuất SRT"); Button txt = secondary("Xuất TXT"); fileButtons.addView(srt, weight()); fileButtons.addView(txt, weight()); output.addView(fileButtons);
        srt.setOnClickListener(v -> exportText(true)); txt.setOnClickListener(v -> exportText(false)); root.addView(output);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setIndeterminate(true); progress.setVisibility(View.GONE); root.addView(progress, match(dp(5)));
        status = text("Sẵn sàng", 13, 0xFF9B93AD); status.setPadding(0,dp(8),0,0); root.addView(status);
    }

    private void pickVideo() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("video/*"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i, PICK_VIDEO);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_VIDEO && result == RESULT_OK && data != null) {
            videoUri = data.getData(); if (videoUri == null) return;
            getContentResolver().takePersistableUriPermission(videoUri, data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION);
            sourceLabel.setText("✓ " + videoUri.getLastPathSegment()); cachedVideo = null; status.setText("Đã chọn video. Hãy nhập SRT/TXT hoặc xuất MP4.");
        } else if(request==IMPORT_SUBTITLE && result==RESULT_OK && data!=null && data.getData()!=null){
            Uri uri=data.getData();busy("Đang đọc phụ đề…",()->{String content;try(java.io.InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new java.io.IOException("Không mở được file");content=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}List<Segment> parsed=SubtitleParser.parse(content);segments.clear();segments.addAll(parsed);},"Đã nhập file phụ đề",this::refreshTimeline);
        }else if(request==PICK_ELEVEN_SAMPLES&&result==RESULT_OK&&data!=null){elevenSampleUris.clear();if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)elevenSampleUris.add(data.getClipData().getItemAt(i).getUri());else if(data.getData()!=null)elevenSampleUris.add(data.getData());elevenCloneFiles.setText("Đã chọn "+elevenSampleUris.size()+" file mẫu");}else if(request==PICK_AZURE_CONSENT&&result==RESULT_OK&&data!=null){azureConsentUri=data.getData();updateAzureFiles();}else if(request==PICK_AZURE_TRAINING&&result==RESULT_OK&&data!=null){azureTrainingUri=data.getData();updateAzureFiles();}
    }

    private void pickAudio(int request,boolean multiple){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,multiple);startActivityForResult(i,request);}
    private void updateAzureFiles(){azurePersonalFiles.setText((azureConsentUri==null?"○":"✓")+" Consent audio   "+(azureTrainingUri==null?"○":"✓")+" Mẫu giọng");}
    private void createElevenVoice(){String name=elevenCloneName.getText().toString().trim(),key=activeElevenKey();if(key.isBlank()){toast("Hãy lưu và chọn hồ sơ ElevenLabs trước");return;}if(name.isBlank()||elevenSampleUris.isEmpty()){toast("Hãy nhập tên voice và chọn file giọng mẫu");return;}busy("Đang upload mẫu giọng lên ElevenLabs…",()->{ArrayList<File> files=new ArrayList<>();for(int i=0;i<elevenSampleUris.size();i++)files.add(FileTools.copyAudioToCache(this,elevenSampleUris.get(i),"clone_sample_"+i));String id=new ElevenLabsClient(key).createInstantVoice(name,files,elevenRemoveNoise.isChecked());List<ElevenLabsClient.Voice> list=new ElevenLabsClient(key).voices();allElevenVoices.clear();allElevenVoices.addAll(list);elevenVoices.clear();elevenVoices.addAll(list);runOnUiThread(()->elevenAccount.setText("Đã tạo voice "+name+" • Voice ID: "+id));},"Voice đã đồng bộ lên ElevenLabs",()->{updateVoiceFacets();refreshElevenVoices();});}
    private void createAzurePersonalVoice(){String key=activeAzureKey();AzureProfileStore.Profile profile=activeAzureProfile();if(key.isBlank()||profile==null){toast("Hãy lưu và chọn hồ sơ Azure trước");return;}if(azureConsentUri==null||azureTrainingUri==null){toast("Hãy chọn file consent và file mẫu giọng");return;}String project=azureProjectId.getText().toString().trim(),consent=azureConsentId.getText().toString().trim(),voiceId=azurePersonalVoiceId.getText().toString().trim(),name=azurePersonalVoiceName.getText().toString().trim(),talent=azureTalentName.getText().toString().trim(),company=azureCompanyName.getText().toString().trim(),locale=azureVoiceLocale.getText().toString().trim();if(project.isBlank()||consent.isBlank()||voiceId.isBlank()||name.isBlank()||talent.isBlank()||company.isBlank()||locale.isBlank()){toast("Hãy nhập đầy đủ thông tin Personal Voice");return;}busy("Azure đang tạo Project và xác minh consent…",()->{File cf=FileTools.copyAudioToCache(this,azureConsentUri,"azure_consent"),tf=FileTools.copyAudioToCache(this,azureTrainingUri,"azure_training");String speaker=new AzureCustomVoiceClient(String.valueOf(azureRegion.getSelectedItem()),key).create(project,consent,voiceId,name,talent,company,locale,cf,tf);getSharedPreferences("azure_personal",0).edit().putString(profile.id,new org.json.JSONObject().put("name",name).put("locale",locale).put("speaker",speaker).toString()).apply();AzureSpeechClient.Voice personal=AzureSpeechClient.Voice.personal(name,locale,speaker);allAzureVoices.add(0,personal);azureVoices.add(0,personal);runOnUiThread(()->{azureAccount.setText("Personal Voice đã tạo • Speaker Profile ID: "+speaker);refreshAzureVoices();azureVoice.setSelection(0);});},"Azure Personal Voice đã được tạo");}

    private void importSubtitle(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/x-subrip","text/plain","application/octet-stream"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,IMPORT_SUBTITLE);}

    private void render() {
        if (videoUri==null) { toast("Hãy chọn video trước"); return; }
        if (!ttsReady() || segments.isEmpty()) { toast("Hãy tạo hoặc nhập phụ đề trước"); return; }
        busy("Đang tạo giọng thuyết minh 0/" + segments.size() + "…", () -> {
            if (cachedVideo == null) cachedVideo = FileTools.copyToCache(this, videoUri, "source_video.mp4");
            ArrayList<File> audio = generateVoiceFiles();
            runOnUiThread(() -> status.setText("Đang ghép audio, phụ đề và video…"));
            float volume = originalAudio.getSelectedItemPosition() == 0 ? 1f : originalAudio.getSelectedItemPosition() == 1 ? .35f : 0f;
            File rendered = MediaEngine.render(this, cachedVideo, segments, audio, volume, burnSubs.isChecked());
            FileTools.publish(this, rendered, "PolyDub_" + System.currentTimeMillis() + ".mp4", "video/mp4", true);
        }, "Hoàn tất! MP4 đã lưu trong Movies/PolyDub Studio");
    }

    private void exportJoinedMp3(){
        if(!ttsReady()||segments.isEmpty()){toast("Hãy nhập hoặc tạo phụ đề trước");return;}
        busy("Đang tạo audio hàng loạt…",()->{ArrayList<File> audio=generateVoiceFiles();runOnUiThread(()->status.setText("Đang nối các đoạn MP3…"));File joined=MediaEngine.joinMp3(this,audio);FileTools.publish(this,joined,"PolyDub_Audio_"+System.currentTimeMillis()+".mp3","audio/mpeg",false);},"Đã lưu MP3 trong Music/PolyDub Studio");
    }

    private ArrayList<File> generateVoiceFiles() throws Exception {
        File dir=new File(getCacheDir(),"voices_v2");dir.mkdirs();ArrayList<File> out=new ArrayList<>();
        if(ttsProvider.getSelectedItemPosition()==2){VbeeProfileStore.Profile profile=activeVbeeProfile();VbeeClient api=new VbeeClient(profile.appId,activeVbeeToken());VbeeClient.Voice voice=selectedVbeeVoice();VbeeClient.Settings settings=vbeeSettings();for(int i=0;i<segments.size();i++){int current=i+1;String spoken=segments.get(i).translated;runOnUiThread(()->status.setText("Vbee "+current+"/"+segments.size()+"…"));out.add(api.speech(dir,i,spoken,voice,settings));vbeeUsage.add(this,profile.id,Math.round(spoken.codePointCount(0,spoken.length())*voice.factor));}}
        else if(ttsProvider.getSelectedItemPosition()==1){AzureProfileStore.Profile profile=activeAzureProfile();AzureSpeechClient api=new AzureSpeechClient(activeAzureKey(),String.valueOf(azureRegion.getSelectedItem()));AzureSpeechClient.Voice voice=selectedAzureVoice();AzureSpeechClient.Settings settings=azureSettings();for(int i=0;i<segments.size();i++){int current=i+1;String spoken=segments.get(i).translated;runOnUiThread(()->status.setText("Azure Speech "+current+"/"+segments.size()+"…"));out.add(api.speech(dir,i,spoken,voice,settings));azureUsage.add(this,profile.id,spoken.codePointCount(0,spoken.length()));}}
        else{ElevenLabsClient api=new ElevenLabsClient(activeElevenKey());ElevenLabsClient.Settings settings=elevenSettings();String voiceId=selectedElevenVoice();for(int i=0;i<segments.size();i++){int current=i+1;runOnUiThread(()->status.setText("ElevenLabs "+current+"/"+segments.size()+"…"));out.add(api.speech(dir,i,segments.get(i).translated,voiceId,settings));}}
        return out;
    }

    private boolean ttsReady(){
        if(ttsProvider.getSelectedItemPosition()==2){if(activeVbeeToken().isBlank()||activeVbeeProfile()==null){toast("Hãy chọn và kết nối một hồ sơ Vbee");return false;}if(vbeeVoices.isEmpty()){toast("Hãy tải thư viện giọng Vbee");return false;}return true;}
        if(ttsProvider.getSelectedItemPosition()==1){if(activeAzureKey().isBlank()||activeAzureProfile()==null){toast("Hãy chọn và kết nối một hồ sơ Azure Speech");return false;}if(azureVoices.isEmpty()){toast("Hãy tải thư viện giọng Azure của hồ sơ đang chọn");return false;}return true;}
        if(activeElevenKey().isBlank()){toast("Hãy chọn và kết nối một hồ sơ ElevenLabs");return false;}
        if(elevenVoices.isEmpty()){toast("Hãy tải thư viện giọng của hồ sơ đang chọn");return false;}return true;
    }

    private String activeElevenKey(){String id=profileStore.active(this);return id.isBlank()?"":secure.load(this,"eleven_"+id);}

    private void initializeProfiles(){
        // Migrate the single v2 key into the first named profile once.
        elevenProfiles.clear();elevenProfiles.addAll(profileStore.list(this));String legacy=secure.load(this,"elevenlabs");
        if(elevenProfiles.isEmpty()&&!legacy.isBlank()){ElevenProfileStore.Profile p=profileStore.add(this,"Hồ sơ ElevenLabs cũ");try{secure.save(this,"eleven_"+p.id,legacy);}catch(Exception ignored){}secure.delete(this,"elevenlabs");elevenProfiles.add(p);}

        refreshProfiles();
    }

    private void refreshProfiles(){
        String[] labels=new String[Math.max(1,elevenProfiles.size())];int selected=0;String active=profileStore.active(this);
        if(elevenProfiles.isEmpty())labels[0]="Chưa có hồ sơ";
        for(int i=0;i<elevenProfiles.size();i++){ElevenProfileStore.Profile p=elevenProfiles.get(i);Integer left=remainingCredits.get(p.id);labels[i]=p.name+(left==null?"":String.format(Locale.US," • còn %,d",left));if(p.id.equals(active))selected=i;}
        elevenProfile.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels){public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);return t;}});
        elevenProfile.setEnabled(!elevenProfiles.isEmpty());
        elevenProfile.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){if(pos<elevenProfiles.size()){creatingNewProfile=false;ElevenProfileStore.Profile profile=elevenProfiles.get(pos);profileStore.active(MainActivity.this,profile.id);elevenProfileName.setText(profile.name);elevenKeyInput.setText(secure.load(MainActivity.this,"eleven_"+profile.id));elevenAccount.setText("Đã chọn "+profile.name+" — nhấn tải thư viện giọng");elevenVoices.clear();refreshElevenVoices();updateExportProviderSummary();}}public void onNothingSelected(android.widget.AdapterView<?> p){}});
        elevenProfile.setSelection(selected);
        if(elevenProfiles.isEmpty())startNewProfile();
    }

    private void startNewProfile(){creatingNewProfile=true;elevenProfileName.setText("");elevenKeyInput.setText("");elevenAccount.setText("Đang tạo hồ sơ mới — nhập tên và API key rồi bấm Lưu hồ sơ");elevenVoices.clear();refreshElevenVoices();elevenProfileName.requestFocus();elevenProfileName.postDelayed(()->{InputMethodManager keyboard=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.showSoftInput(elevenProfileName,InputMethodManager.SHOW_IMPLICIT);},180);}

    private void saveElevenProfile(){
        String name=elevenProfileName.getText().toString().trim(),key=elevenKeyInput.getText().toString().trim();if(name.isEmpty()||key.isEmpty()){toast("Hãy nhập tên hồ sơ và API key");return;}
        try{int pos=elevenProfile.getSelectedItemPosition();ElevenProfileStore.Profile profile;if(!creatingNewProfile&&pos>=0&&pos<elevenProfiles.size()){profile=elevenProfiles.get(pos);profileStore.rename(this,profile.id,name);}else profile=profileStore.add(this,name);secure.save(this,"eleven_"+profile.id,key);profileStore.active(this,profile.id);creatingNewProfile=false;elevenProfiles.clear();elevenProfiles.addAll(profileStore.list(this));refreshProfiles();toast("Đã lưu hồ sơ "+name);}catch(Exception e){error(e.getMessage());}
    }

    private void deleteElevenProfile(){int pos=elevenProfile.getSelectedItemPosition();if(creatingNewProfile||pos<0||pos>=elevenProfiles.size()){toast("Chưa chọn hồ sơ để xóa");return;}ElevenProfileStore.Profile p=elevenProfiles.get(pos);new AlertDialog.Builder(this).setTitle("Xóa hồ sơ?").setMessage("Xóa "+p.name+" và API key đã lưu trên điện thoại?").setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,w)->{secure.delete(this,"eleven_"+p.id);profileStore.remove(this,p.id);remainingCredits.remove(p.id);elevenProfiles.clear();elevenProfiles.addAll(profileStore.list(this));refreshProfiles();}).show();}

    private void refreshAllCredits(){
        if(elevenProfiles.isEmpty()){toast("Chưa có hồ sơ để kiểm tra");return;}
        busy("Đang kiểm tra credits 0/"+elevenProfiles.size()+"…",()->{long used=0,limit=0,left=0;int ok=0,errors=0;remainingCredits.clear();
            for(int i=0;i<elevenProfiles.size();i++){ElevenProfileStore.Profile p=elevenProfiles.get(i);int current=i+1;runOnUiThread(()->status.setText("Đang kiểm tra credits "+current+"/"+elevenProfiles.size()+"…"));String key=secure.load(this,"eleven_"+p.id);if(key.isBlank()){errors++;continue;}try{ElevenLabsClient.CreditInfo info=new ElevenLabsClient(key).credits();used+=info.used;limit+=info.limit;left+=info.remaining;remainingCredits.put(p.id,info.remaining);ok++;}catch(Exception ignored){errors++;}}
            long totalUsed=used,totalLimit=limit,totalLeft=left;int totalOk=ok,totalErrors=errors;runOnUiThread(()->{elevenTotalCredits.setText(String.format(Locale.US,"Còn lại: %,d credits\nĐã dùng: %,d / Tổng hạn mức: %,d\n%d hồ sơ hợp lệ%s",totalLeft,totalUsed,totalLimit,totalOk,totalErrors>0?" • "+totalErrors+" lỗi":""));refreshProfiles();});
        },"Đã cập nhật tổng credits");
    }

    private void connectActiveEleven(){String value=elevenKeyInput.getText().toString().trim();int pos=elevenProfile.getSelectedItemPosition();if(pos<0||pos>=elevenProfiles.size()){toast("Hãy lưu hồ sơ trước");return;}if(value.isEmpty()){toast("Hồ sơ chưa có API key");return;}ElevenProfileStore.Profile p=elevenProfiles.get(pos);try{secure.save(this,"eleven_"+p.id,value);profileStore.active(this,p.id);}catch(Exception e){error(e.getMessage());return;}busy("Đang tải voice của "+p.name+"…",()->{ElevenLabsClient c=new ElevenLabsClient(value);List<ElevenLabsClient.Voice> list=c.voices();String info=c.subscription();allElevenVoices.clear();allElevenVoices.addAll(list);elevenVoices.clear();elevenVoices.addAll(list);runOnUiThread(()->elevenAccount.setText(p.name+" • "+info+" • "+list.size()+" voices"));},"Đã chuyển sang "+p.name,()->{updateVoiceFacets();refreshElevenVoices();});}
    private String selectedElevenVoice(){int p=elevenVoice.getSelectedItemPosition();return p>=0&&p<elevenVoices.size()?elevenVoices.get(p).id:"";}
    private ElevenLabsClient.Settings elevenSettings(){ElevenLabsClient.Settings s=new ElevenLabsClient.Settings();s.model=elevenModelIds[elevenModel.getSelectedItemPosition()];s.speed=elevenSpeed.getProgress()/100d;s.stability=elevenStability.getProgress()/100d;s.similarity=elevenSimilarity.getProgress()/100d;s.style=elevenStyle.getProgress()/100d;s.speakerBoost=elevenBoost.isChecked();return s;}
    private void refreshElevenVoices(){String[] names=new String[elevenVoices.size()];for(int i=0;i<names.length;i++)names[i]=elevenVoices.get(i).toString();elevenVoice.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names){public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);return t;}});}

    private void initializeAzureProfiles(){azureProfiles.clear();azureProfiles.addAll(azureStore.list(this));refreshAzureProfiles();}
    private void refreshAzureProfiles(){String[] labels=new String[Math.max(1,azureProfiles.size())];int selected=0;String active=azureStore.active(this);if(azureProfiles.isEmpty())labels[0]="Chưa có hồ sơ";for(int i=0;i<azureProfiles.size();i++){AzureProfileStore.Profile p=azureProfiles.get(i);labels[i]=p.name+" • "+p.region;if(p.id.equals(active))selected=i;}azureProfile.setAdapter(darkAdapter(labels));azureProfile.setEnabled(!azureProfiles.isEmpty());azureProfile.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View view,int pos,long id){if(pos<azureProfiles.size()){creatingAzureProfile=false;AzureProfileStore.Profile p=azureProfiles.get(pos);azureStore.active(MainActivity.this,p.id);azureProfileName.setText(p.name);azureKeyInput.setText(secure.load(MainActivity.this,"azure_"+p.id));azureQuotaInput.setText(Long.toString(p.monthlyLimit));selectAzureRegion(p.region);azureAccount.setText("Đã chọn "+p.name+" — nhấn tải thư viện giọng");azureVoices.clear();refreshAzureVoices();updateExportProviderSummary();}}public void onNothingSelected(AdapterView<?> p){}});azureProfile.setSelection(selected);if(azureProfiles.isEmpty())startNewAzureProfile();refreshAzureUsage();}
    private void startNewAzureProfile(){creatingAzureProfile=true;azureProfileName.setText("");azureKeyInput.setText("");azureQuotaInput.setText("500000");selectAzureRegion("southeastasia");azureAccount.setText("Hồ sơ Azure mới — nhập Speech Key và đúng Region");azureVoices.clear();refreshAzureVoices();azureProfileName.requestFocus();azureProfileName.postDelayed(()->{InputMethodManager keyboard=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.showSoftInput(azureProfileName,InputMethodManager.SHOW_IMPLICIT);},180);}
    private void saveAzureProfile(){String name=azureProfileName.getText().toString().trim(),key=azureKeyInput.getText().toString().trim(),region=String.valueOf(azureRegion.getSelectedItem());long quota=parseLong(azureQuotaInput.getText().toString(),0);if(name.isEmpty()||key.isEmpty()||quota<=0){toast("Hãy nhập tên, Speech Key, Region và hạn mức tháng");return;}try{int pos=azureProfile.getSelectedItemPosition();AzureProfileStore.Profile p;if(!creatingAzureProfile&&pos>=0&&pos<azureProfiles.size()){p=azureProfiles.get(pos);azureStore.update(this,p.id,name,region,quota);p=new AzureProfileStore.Profile(p.id,name,region,quota);}else p=azureStore.add(this,name,region,quota);secure.save(this,"azure_"+p.id,key);azureStore.active(this,p.id);creatingAzureProfile=false;azureProfiles.clear();azureProfiles.addAll(azureStore.list(this));refreshAzureProfiles();refreshAzureUsage();toast("Đã lưu hồ sơ Azure "+name);}catch(Exception e){error(e.getMessage());}}
    private void deleteAzureProfile(){int pos=azureProfile.getSelectedItemPosition();if(creatingAzureProfile||pos<0||pos>=azureProfiles.size()){toast("Chưa chọn hồ sơ Azure để xóa");return;}AzureProfileStore.Profile p=azureProfiles.get(pos);new AlertDialog.Builder(this).setTitle("Xóa hồ sơ Azure?").setMessage("Xóa "+p.name+" và Speech Key đã lưu trên điện thoại?").setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,w)->{secure.delete(this,"azure_"+p.id);azureStore.remove(this,p.id);azureProfiles.clear();azureProfiles.addAll(azureStore.list(this));refreshAzureProfiles();refreshAzureUsage();}).show();}
    private void connectActiveAzure(){String key=azureKeyInput.getText().toString().trim();int pos=azureProfile.getSelectedItemPosition();if(creatingAzureProfile||pos<0||pos>=azureProfiles.size()){toast("Hãy lưu hồ sơ Azure trước");return;}if(key.isEmpty()){toast("Hồ sơ chưa có Speech Key");return;}AzureProfileStore.Profile old=azureProfiles.get(pos);String region=String.valueOf(azureRegion.getSelectedItem());long quota=parseLong(azureQuotaInput.getText().toString(),old.monthlyLimit);azureStore.update(this,old.id,azureProfileName.getText().toString().trim(),region,quota);AzureProfileStore.Profile p=new AzureProfileStore.Profile(old.id,azureProfileName.getText().toString().trim(),region,quota);azureProfiles.set(pos,p);try{secure.save(this,"azure_"+p.id,key);azureStore.active(this,p.id);}catch(Exception e){error(e.getMessage());return;}busy("Đang tải voice Azure của "+p.name+"…",()->{List<AzureSpeechClient.Voice> list=new AzureSpeechClient(key,region).voices();String saved=getSharedPreferences("azure_personal",0).getString(p.id,"");if(!saved.isBlank()){try{org.json.JSONObject j=new org.json.JSONObject(saved);list.add(0,AzureSpeechClient.Voice.personal(j.getString("name"),j.getString("locale"),j.getString("speaker")));}catch(Exception ignored){}}allAzureVoices.clear();allAzureVoices.addAll(list);azureVoices.clear();azureVoices.addAll(list);runOnUiThread(()->azureAccount.setText(p.name+" • "+region+" • "+list.size()+" voices"));},"Đã kết nối Azure Speech",()->{updateVoiceFacets();refreshAzureVoices();});}
    private AzureProfileStore.Profile activeAzureProfile(){String id=azureStore.active(this);for(AzureProfileStore.Profile p:azureProfiles)if(p.id.equals(id))return p;return null;}
    private String activeAzureKey(){AzureProfileStore.Profile p=activeAzureProfile();return p==null?"":secure.load(this,"azure_"+p.id);}
    private AzureSpeechClient.Voice selectedAzureVoice(){int pos=azureVoice.getSelectedItemPosition();return pos>=0&&pos<azureVoices.size()?azureVoices.get(pos):null;}
    private AzureSpeechClient.Settings azureSettings(){AzureSpeechClient.Settings s=new AzureSpeechClient.Settings();s.speed=azureSpeed.getProgress()/100d;s.pitch=azurePitch.getProgress();s.volume=azureVolume.getProgress();s.styleDegree=azureStyleDegree.getProgress()/100d;s.style=String.valueOf(azureStyle.getSelectedItem());return s;}
    private void refreshAzureVoices(){String[] labels=new String[Math.max(1,azureVoices.size())];if(azureVoices.isEmpty())labels[0]="Kết nối để tải danh sách voice";else for(int i=0;i<azureVoices.size();i++)labels[i]=azureVoices.get(i).toString();azureVoice.setAdapter(darkAdapter(labels));azureVoice.setEnabled(!azureVoices.isEmpty());refreshAzureStyles();}
    private void refreshAzureStyles(){AzureSpeechClient.Voice voice=selectedAzureVoice();ArrayList<String> styles=new ArrayList<>();styles.add("Mặc định");if(voice!=null)styles.addAll(voice.styles);azureStyle.setAdapter(darkAdapter(styles.toArray(new String[0])));azureStyle.setEnabled(styles.size()>1);}
    private void selectAzureRegion(String region){for(int i=0;i<azureRegions.length;i++)if(azureRegions[i].equals(region)){azureRegion.setSelection(i);return;}}
    private void refreshAzureUsage(){long used=0,limit=0;for(AzureProfileStore.Profile p:azureProfiles){used+=azureUsage.get(this,p.id);limit+=p.monthlyLimit;}long left=Math.max(0,limit-used);azureTotalUsage.setText(String.format(Locale.US,"Azure tháng này (trên thiết bị)\nCòn ước tính: %,d ký tự\nĐã tạo: %,d / Hạn mức khai báo: %,d",left,used,limit));}
    private void updateExportProviderSummary(){if(outputProviderSummary==null)return;int provider=ttsProvider==null?0:ttsProvider.getSelectedItemPosition();String service;if(provider==2){VbeeProfileStore.Profile p=activeVbeeProfile();VbeeClient.Voice v=selectedVbeeVoice();outputProviderSummary.setText("Đang dùng: Vbee AIVoice\nHồ sơ: "+(p==null?"chưa chọn":p.name)+"\nVoice: "+(v==null?"chưa tải":v.name+" • x"+String.format(Locale.US,"%.1f",v.factor)));service="Vbee";}else if(provider==1){AzureProfileStore.Profile p=activeAzureProfile();AzureSpeechClient.Voice v=selectedAzureVoice();outputProviderSummary.setText("Đang dùng: Azure Speech\nHồ sơ: "+(p==null?"chưa chọn":p.name)+"\nVoice/model: "+(v==null?"chưa tải":v.displayName+" • "+v.voiceType));service="Azure Speech";}else{String name="chưa chọn";int pos=elevenProfile==null?-1:elevenProfile.getSelectedItemPosition();if(pos>=0&&pos<elevenProfiles.size())name=elevenProfiles.get(pos).name;String voice=elevenVoice!=null&&elevenVoice.getSelectedItem()!=null?String.valueOf(elevenVoice.getSelectedItem()):"chưa tải";outputProviderSummary.setText("Đang dùng: ElevenLabs\nHồ sơ: "+name+"\nVoice: "+voice);service="ElevenLabs";}if(mp4Button!=null)mp4Button.setText("Tạo bằng "+service+" & xuất MP4");if(mp3Button!=null)mp3Button.setText("Tạo bằng "+service+" & nối MP3");}
    private void updateProviderPanels(){if(elevenOptions==null)return;int p=ttsProvider.getSelectedItemPosition();elevenOptions.setVisibility(p==0?View.VISIBLE:View.GONE);azureOptions.setVisibility(p==1?View.VISIBLE:View.GONE);vbeeOptions.setVisibility(p==2?View.VISIBLE:View.GONE);if(voiceFilterOptions!=null){ViewGroup old=(ViewGroup)voiceFilterOptions.getParent();if(old!=null)old.removeView(voiceFilterOptions);LinearLayout panel=p==0?elevenOptions:p==1?azureOptions:vbeeOptions;Spinner target=p==0?elevenVoice:p==1?azureVoice:vbeeVoice;View direct=target;while(direct.getParent()!=panel&&direct.getParent() instanceof View)direct=(View)direct.getParent();int index=panel.indexOfChild(direct);panel.addView(voiceFilterOptions,Math.max(0,index));}}

    private void initializeVbeeProfiles(){vbeeProfiles.clear();vbeeProfiles.addAll(vbeeStore.list(this));refreshVbeeProfiles();}
    private void refreshVbeeProfiles(){String[] labels=new String[Math.max(1,vbeeProfiles.size())];int selected=0;String active=vbeeStore.active(this);if(vbeeProfiles.isEmpty())labels[0]="Chưa có hồ sơ";for(int i=0;i<vbeeProfiles.size();i++){VbeeProfileStore.Profile p=vbeeProfiles.get(i);labels[i]=p.name+" • "+p.appId;if(p.id.equals(active))selected=i;}vbeeProfile.setAdapter(darkAdapter(labels));vbeeProfile.setEnabled(!vbeeProfiles.isEmpty());vbeeProfile.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?>parent,View view,int pos,long id){if(pos<vbeeProfiles.size()){creatingVbeeProfile=false;VbeeProfileStore.Profile p=vbeeProfiles.get(pos);vbeeStore.active(MainActivity.this,p.id);vbeeProfileName.setText(p.name);vbeeAppId.setText(p.appId);vbeeToken.setText(secure.load(MainActivity.this,"vbee_"+p.id));vbeeQuotaInput.setText(Long.toString(p.limit));vbeeAccount.setText("Đã chọn "+p.name+" — nhấn tải thư viện giọng");vbeeVoices.clear();refreshVbeeVoices();updateExportProviderSummary();}}public void onNothingSelected(AdapterView<?>p){}});vbeeProfile.setSelection(selected);if(vbeeProfiles.isEmpty())startNewVbeeProfile();refreshVbeeUsage();}
    private void startNewVbeeProfile(){creatingVbeeProfile=true;vbeeProfileName.setText("");vbeeAppId.setText("");vbeeToken.setText("");vbeeQuotaInput.setText("100000");vbeeAccount.setText("Hồ sơ Vbee mới — nhập App ID và Bearer Token");vbeeVoices.clear();refreshVbeeVoices();vbeeProfileName.requestFocus();}
    private void saveVbeeProfile(){String name=vbeeProfileName.getText().toString().trim(),app=vbeeAppId.getText().toString().trim(),token=vbeeToken.getText().toString().trim();long limit=parseLong(vbeeQuotaInput.getText().toString(),0);if(name.isEmpty()||app.isEmpty()||token.isEmpty()||limit<=0){toast("Hãy nhập tên, App ID, Bearer Token và hạn mức điểm");return;}try{int pos=vbeeProfile.getSelectedItemPosition();VbeeProfileStore.Profile p;if(!creatingVbeeProfile&&pos>=0&&pos<vbeeProfiles.size()){p=vbeeProfiles.get(pos);vbeeStore.update(this,p.id,name,app,limit);p=new VbeeProfileStore.Profile(p.id,name,app,limit);}else p=vbeeStore.add(this,name,app,limit);secure.save(this,"vbee_"+p.id,token);vbeeStore.active(this,p.id);creatingVbeeProfile=false;vbeeProfiles.clear();vbeeProfiles.addAll(vbeeStore.list(this));refreshVbeeProfiles();toast("Đã lưu hồ sơ Vbee "+name);}catch(Exception e){error(e.getMessage());}}
    private void deleteVbeeProfile(){int pos=vbeeProfile.getSelectedItemPosition();if(creatingVbeeProfile||pos<0||pos>=vbeeProfiles.size()){toast("Chưa chọn hồ sơ Vbee để xóa");return;}VbeeProfileStore.Profile p=vbeeProfiles.get(pos);new AlertDialog.Builder(this).setTitle("Xóa hồ sơ Vbee?").setMessage("Xóa "+p.name+" và token đã lưu trên điện thoại?").setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,w)->{secure.delete(this,"vbee_"+p.id);vbeeStore.remove(this,p.id);vbeeProfiles.clear();vbeeProfiles.addAll(vbeeStore.list(this));refreshVbeeProfiles();}).show();}
    private void connectActiveVbee(){int pos=vbeeProfile.getSelectedItemPosition();if(creatingVbeeProfile||pos<0||pos>=vbeeProfiles.size()){toast("Hãy lưu hồ sơ Vbee trước");return;}String token=vbeeToken.getText().toString().trim(),app=vbeeAppId.getText().toString().trim();if(token.isEmpty()||app.isEmpty()){toast("Thiếu App ID hoặc Bearer Token");return;}VbeeProfileStore.Profile old=vbeeProfiles.get(pos);long limit=parseLong(vbeeQuotaInput.getText().toString(),old.limit);VbeeProfileStore.Profile p=new VbeeProfileStore.Profile(old.id,vbeeProfileName.getText().toString().trim(),app,limit);vbeeStore.update(this,p.id,p.name,app,limit);vbeeProfiles.set(pos,p);try{secure.save(this,"vbee_"+p.id,token);vbeeStore.active(this,p.id);}catch(Exception e){error(e.getMessage());return;}busy("Đang tải voice Vbee…",()->{List<VbeeClient.Voice> list=new VbeeClient(app,token).voices();allVbeeVoices.clear();allVbeeVoices.addAll(list);vbeeVoices.clear();vbeeVoices.addAll(list);runOnUiThread(()->vbeeAccount.setText(p.name+" • "+list.size()+" voices"));},"Đã kết nối Vbee",()->{updateVoiceFacets();refreshVbeeVoices();});}
    private VbeeProfileStore.Profile activeVbeeProfile(){String id=vbeeStore.active(this);for(VbeeProfileStore.Profile p:vbeeProfiles)if(p.id.equals(id))return p;return null;}
    private String activeVbeeToken(){VbeeProfileStore.Profile p=activeVbeeProfile();return p==null?"":secure.load(this,"vbee_"+p.id);}
    private VbeeClient.Voice selectedVbeeVoice(){int p=vbeeVoice==null?-1:vbeeVoice.getSelectedItemPosition();return p>=0&&p<vbeeVoices.size()?vbeeVoices.get(p):null;}
    private void refreshVbeeVoices(){String[] labels=new String[Math.max(1,vbeeVoices.size())];if(vbeeVoices.isEmpty())labels[0]="Kết nối để tải danh sách voice";else for(int i=0;i<vbeeVoices.size();i++)labels[i]=vbeeVoices.get(i).toString();vbeeVoice.setAdapter(darkAdapter(labels));vbeeVoice.setEnabled(!vbeeVoices.isEmpty());updateExportProviderSummary();}
    private VbeeClient.Settings vbeeSettings(){VbeeClient.Settings s=new VbeeClient.Settings();s.speed=vbeeSpeed.getProgress()/100d;s.bitrate=Integer.parseInt(String.valueOf(vbeeBitrate.getSelectedItem()).split(" ")[0]);s.sampleRate=Integer.parseInt(String.valueOf(vbeeSampleRate.getSelectedItem()).split(" ")[0]);return s;}
    private void refreshVbeeUsage(){long used=0,limit=0;for(VbeeProfileStore.Profile p:vbeeProfiles){used+=vbeeUsage.get(this,p.id);limit+=p.limit;}vbeeTotalUsage.setText(String.format(Locale.US,"Vbee tháng này (trên thiết bị)\nCòn ước tính: %,d điểm\nĐã dùng: %,d / Hạn mức khai báo: %,d",Math.max(0,limit-used),used,limit));}
    private void filterCurrentVoices(){if(voiceCatalogFilter==null||voiceCountry==null||voiceGender==null)return;String q=voiceCatalogFilter.getText().toString().trim().toLowerCase(Locale.ROOT),country=String.valueOf(voiceCountry.getSelectedItem()),gender=String.valueOf(voiceGender.getSelectedItem());int p=ttsProvider.getSelectedItemPosition();if(p==0){elevenVoices.clear();for(ElevenLabsClient.Voice v:allElevenVoices)if(matchVoice(v.toString(),v.language+" "+v.accent,v.gender,q,country,gender))elevenVoices.add(v);refreshElevenVoices();}else if(p==1){azureVoices.clear();for(AzureSpeechClient.Voice v:allAzureVoices)if(matchVoice(v.toString(),v.locale,v.gender,q,country,gender))azureVoices.add(v);refreshAzureVoices();}else{vbeeVoices.clear();for(VbeeClient.Voice v:allVbeeVoices)if(matchVoice(v.toString(),v.language,v.gender,q,country,gender))vbeeVoices.add(v);refreshVbeeVoices();}}
    private boolean matchVoice(String full,String place,String sex,String q,String country,String gender){boolean qok=q.isBlank()||full.toLowerCase(Locale.ROOT).contains(q);boolean cok=country.startsWith("Tất cả")||place.equalsIgnoreCase(country);String g=sex.toLowerCase(Locale.ROOT);boolean gok=gender.startsWith("Tất cả")||(gender.equals("Nữ")&&(g.contains("female")||g.contains("nữ")))||(gender.equals("Nam")&&(g.equals("male")||g.contains("nam")));return qok&&cok&&gok;}
    private AdapterView.OnItemSelectedListener filterListener(){return new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?>p,View v,int pos,long id){filterCurrentVoices();}public void onNothingSelected(AdapterView<?>p){}};}
    private void updateVoiceFacets(){if(voiceCountry==null)return;TreeSet<String> places=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);int p=ttsProvider.getSelectedItemPosition();if(p==0){for(ElevenLabsClient.Voice v:allElevenVoices){String x=(v.language+" "+v.accent).trim();if(!x.isBlank())places.add(x);}}else if(p==1){for(AzureSpeechClient.Voice v:allAzureVoices)if(!v.locale.isBlank())places.add(v.locale);}else{for(VbeeClient.Voice v:allVbeeVoices)if(!v.language.isBlank())places.add(v.language);}ArrayList<String> list=new ArrayList<>();list.add("Tất cả quốc gia");list.addAll(places);voiceCountry.setAdapter(darkAdapter(list.toArray(new String[0])));voiceGender.setAdapter(darkAdapter(new String[]{"Tất cả giới tính","Nữ","Nam"}));}
    private void syncCurrentProvider(){int p=ttsProvider.getSelectedItemPosition();if(p==0)connectActiveEleven();else if(p==1)connectActiveAzure();else connectActiveVbee();}

    private void exportText(boolean srt) {
        if (segments.isEmpty()) { toast("Chưa có phụ đề để xuất"); return; }
        busy("Đang xuất " + (srt ? "SRT" : "TXT") + "…", () -> {
            String name = "PolyDub_" + System.currentTimeMillis() + (srt ? ".srt" : ".txt");
            File f = FileTools.write(this, name, srt ? FileTools.srt(segments, true) : FileTools.transcript(segments));
            FileTools.publish(this, f, name, srt ? "application/x-subrip" : "text/plain", false);
        }, "Đã lưu trong Documents/PolyDub Studio");
    }

    private void refreshTimeline() {
        timeline.removeAllViews();
        for (int i = 0; i < segments.size(); i++) timeline.addView(segmentCard(i, segments.get(i)));
    }

    private View segmentCard(int index, Segment segment) {
        LinearLayout card = column(8); card.setPadding(dp(12),dp(12),dp(12),dp(12)); card.setBackgroundResource(com.moon.polydub.R.drawable.button_secondary);
        TextView number = text(String.format(Locale.US, "ĐOẠN %02d", index + 1), 12, 0xFF3298E8); number.setTypeface(Typeface.DEFAULT_BOLD); card.addView(number);
        LinearLayout times = new LinearLayout(this); times.setOrientation(LinearLayout.HORIZONTAL);
        EditText start = edit("Bắt đầu"); start.setText(decimal(segment.start)); EditText end = edit("Kết thúc"); end.setText(decimal(segment.end));
        times.addView(start, weight()); times.addView(end, weight()); card.addView(times);
        EditText source = edit("Lời thoại gốc"); source.setText(segment.source); source.setMinLines(2); card.addView(source);
        EditText translated = edit("Phụ đề đã dịch"); translated.setText(segment.translated); translated.setMinLines(2); card.addView(translated);
        watch(start, s -> segment.start = number(s, segment.start)); watch(end, s -> segment.end = number(s, segment.end));
        watch(source, s -> segment.source = s); watch(translated, s -> segment.translated = s);
        return card;
    }

    private interface Work { void run() throws Exception; }
    private void busy(String message, Work work, String success) { busy(message, work, success, null); }
    private void busy(String message, Work work, String success, Runnable after) {
        progress.setVisibility(View.VISIBLE); status.setText(message); setEnabled(root, false);
        worker.execute(() -> { try { work.run(); runOnUiThread(() -> { progress.setVisibility(View.GONE); status.setText(success); setEnabled(root, true); if (after != null) after.run(); }); }
            catch (Exception e) { runOnUiThread(() -> { progress.setVisibility(View.GONE); setEnabled(root, true); status.setText("Có lỗi"); error(e.getMessage()); }); } });
    }
    private void setEnabled(ViewGroup group, boolean enabled) {
        for (int i=0;i<group.getChildCount();i++) { View v=group.getChildAt(i); if (v instanceof Button || v instanceof EditText || v instanceof Spinner || v instanceof CheckBox) v.setEnabled(enabled); if (v instanceof ViewGroup) setEnabled((ViewGroup)v, enabled); }
    }
    private void error(String message) { new AlertDialog.Builder(this).setTitle("Không thể hoàn tất").setMessage(message == null ? "Lỗi không xác định" : message).setPositiveButton("Đóng", null).show(); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private LinearLayout column(int gap) { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setDividerPadding(dp(gap)); return l; }
    private LinearLayout panel() { LinearLayout l=column(10); l.setPadding(dp(16),dp(16),dp(16),dp(16)); l.setBackgroundResource(R.drawable.panel); LinearLayout.LayoutParams p=match(-2); p.setMargins(0,dp(16),0,0); l.setLayoutParams(p); return l; }
    private TextView sectionTitle(String s) {int color=s.startsWith("1 ")?0xFF00A854:s.startsWith("2 ")?0xFFE67E22:s.startsWith("3 ")?0xFF1565C0:s.startsWith("4 ")?0xFFF9A825:s.startsWith("5 ")?0xFFD32F2F:s.startsWith("6 ")?0xFF00BFA5:Color.WHITE;TextView t=text(s,17,color);t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding(0,0,0,dp(8));return t;}
    private TextView gradientTitle(String s,int start,int end,int outline){TextView t=new OutlinedGradientTextView(this,start,end,outline);t.setText(s);t.setTextSize(17);t.setTextColor(Color.WHITE);t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding(dp(3),dp(2),dp(3),dp(10));return t;}
    private TextView text(String s,int size,int color) { TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setLineSpacing(0,1.12f); return t; }
    private EditText edit(String hint) { EditText e=new EditText(this); e.setHint(hint); e.setHintTextColor(0xFF85878C); e.setTextColor(Color.WHITE); e.setTextSize(14); e.setBackgroundResource(R.drawable.edit_rounded); e.setPadding(dp(14),dp(11),dp(14),dp(11)); LinearLayout.LayoutParams p=match(-2); p.setMargins(0,dp(4),0,dp(4)); e.setLayoutParams(p); return e; }
    private Button primary(String s) { return button(s,R.drawable.button_primary); }
    private Button secondary(String s) { return button(s,R.drawable.button_secondary); }
    private Button button(String s,int bg) { Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(14); b.setTypeface(Typeface.DEFAULT_BOLD); b.setAllCaps(false); b.setBackgroundResource(bg); LinearLayout.LayoutParams p=match(dp(52)); p.setMargins(dp(3),dp(6),dp(3),dp(3)); b.setLayoutParams(p); return b; }
    private Spinner spinner(String[] items) { Spinner s=new Spinner(this); ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,items){public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);return t;}}; s.setAdapter(a); s.setBackgroundResource(R.drawable.button_secondary); return s; }
    private ArrayAdapter<String> darkAdapter(String[] items){return new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,items){public View getView(int p,View v,ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);return t;}};}
    private SeekBar setting(LinearLayout parent,String label,int min,int max,int value){
        TextView valueLabel=text(label+": "+(value/100f),12,0xFFB8B1CA);parent.addView(valueLabel);SeekBar bar=new SeekBar(this);bar.setMin(min);bar.setMax(max);bar.setProgress(value);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean from){valueLabel.setText(label+": "+String.format(Locale.US,"%.2f",p/100f));}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});parent.addView(bar);return bar;
    }
    private SeekBar settingRaw(LinearLayout parent,String label,int min,int max,int value,String suffix){TextView valueLabel=text(label+": "+value+suffix,12,0xFFB8B1CA);parent.addView(valueLabel);SeekBar bar=new SeekBar(this);bar.setMin(min);bar.setMax(max);bar.setProgress(value);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean from){valueLabel.setText(label+": "+p+suffix);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});parent.addView(bar);return bar;}
    private View labeled(String label, View view) { LinearLayout l=column(4); l.addView(text(label,12,0xFF9B93AD)); l.addView(view,match(dp(48))); return l; }
    private LinearLayout.LayoutParams match(int h) { return new LinearLayout.LayoutParams(-1,h); }
    private LinearLayout.LayoutParams weight() { LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(52),1); p.setMargins(dp(3),0,dp(3),0); return p; }
    private int dp(int x) { return Math.round(x*getResources().getDisplayMetrics().density); }
    private static String decimal(double d) { return String.format(Locale.US,"%.2f",d); }
    private static double number(String s,double fallback) { try{return Double.parseDouble(s);}catch(Exception e){return fallback;} }
    private static long parseLong(String s,long fallback){try{return Long.parseLong(s.trim());}catch(Exception e){return fallback;}}
    private interface Changed { void value(String s); }
    private static void watch(EditText e, Changed c) { e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c1,int a){} public void onTextChanged(CharSequence s,int st,int b,int c2){c.value(s.toString());}public void afterTextChanged(Editable x){}}); }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
