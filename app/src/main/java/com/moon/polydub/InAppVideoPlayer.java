package com.moon.polydub;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;
import java.util.Locale;

public final class InAppVideoPlayer extends FrameLayout {
    public interface FloatListener { void onFloatChanged(boolean floating); }

    private final VideoView video;
    private final FrameLayout controls;
    private final TextView play;
    private final TextView current;
    private final TextView duration;
    private final TextView pip;
    private final SeekBar seek;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ScaleGestureDetector scaleDetector;
    private FloatListener floatListener;
    private boolean floating;
    private boolean seeking;
    private float scale = 1f;
    private float dragX, dragY;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (video.isPrepared()) {
                int p = video.getCurrentPosition(), d = video.getDuration();
                if (!seeking && d > 0) seek.setProgress((int)(1000L * p / d));
                current.setText(format(p)); duration.setText(format(d));
                play.setText(video.isPlaying() ? "❚❚" : "▶");
            }
            handler.postDelayed(this, 250);
        }
    };
    private final Runnable hide = () -> { if (video.isPlaying()) controls.animate().alpha(0f).setDuration(180).withEndAction(() -> controls.setVisibility(INVISIBLE)).start(); };

    public InAppVideoPlayer(Context context) {
        super(context);
        setBackgroundColor(Color.TRANSPARENT);
        setClipChildren(false);
        setClipToPadding(false);

        video = new VideoView(context) {
            private boolean prepared;
            @Override public void setOnPreparedListener(android.media.MediaPlayer.OnPreparedListener l) {
                super.setOnPreparedListener(mp -> { prepared=true; if(l!=null)l.onPrepared(mp); });
            }
            boolean isPreparedInternal(){ return prepared; }
        };
        addView(video, new LayoutParams(-1,-1));

        controls = new FrameLayout(context);
        controls.setBackground(overlayBackground());
        addView(controls, new LayoutParams(-1,-1));

        LinearLayout center = new LinearLayout(context);
        center.setGravity(Gravity.CENTER);
        center.setOrientation(LinearLayout.HORIZONTAL);
        center.addView(action("↶ 10", v -> seekBy(-10000)), buttonParams());
        play = action("▶", v -> toggle());
        play.setTextSize(30); center.addView(play, buttonParams());
        center.addView(action("10 ↷", v -> seekBy(10000)), buttonParams());
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);
        controls.addView(center,cp);

        pip = action("▣", v -> {
            floating=!floating;
            pip.setText(floating ? "↙" : "▣");
            if(floatListener!=null) floatListener.onFloatChanged(floating);
        });
        pip.setContentDescription("Trình phát nổi");
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
        pp.setMargins(0,dp(8),dp(8),0); controls.addView(pip,pp);

        LinearLayout bottom = new LinearLayout(context);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        current = label("00:00"); duration=label("00:00");
        seek = new SeekBar(context); seek.setMax(1000);
        bottom.addView(current,new LinearLayout.LayoutParams(-2,-2));
        bottom.addView(seek,new LinearLayout.LayoutParams(0,-2,1f));
        bottom.addView(duration,new LinearLayout.LayoutParams(-2,-2));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        bp.setMargins(dp(8),0,dp(8),dp(6)); controls.addView(bottom,bp);

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){seeking=true;showControls();}
            public void onProgressChanged(SeekBar b,int p,boolean from){if(from&&video.getDuration()>0)current.setText(format((int)(video.getDuration()*p/1000L)));}
            public void onStopTrackingTouch(SeekBar b){if(video.getDuration()>0)video.seekTo((int)(video.getDuration()*b.getProgress()/1000L));seeking=false;scheduleHide();}
        });
        setOnClickListener(v -> showControls());
        scaleDetector = new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                if(!floating)return false;
                scale=Math.max(.65f,Math.min(1.65f,scale*d.getScaleFactor()));
                setScaleX(scale);setScaleY(scale);return true;
            }
        });
        setOnTouchListener((v,e)->{
            scaleDetector.onTouchEvent(e);
            if(!floating)return false;
            if(e.getPointerCount()>1)return true;
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){dragX=e.getRawX()-getTranslationX();dragY=e.getRawY()-getTranslationY();showControls();return true;}
            if(e.getActionMasked()==MotionEvent.ACTION_MOVE){setTranslationX(e.getRawX()-dragX);setTranslationY(e.getRawY()-dragY);return true;}
            return true;
        });
        video.setOnCompletionListener(mp->{play.setText("▶");showControls();});
        handler.post(ticker);
    }

    public VideoView videoView(){return video;}
    public void setFloatListener(FloatListener l){floatListener=l;}
    public void setFloatingState(boolean value){
        floating=value; pip.setText(value?"↙":"▣");
        if(!value){scale=1f;setScaleX(1f);setScaleY(1f);setTranslationX(0);setTranslationY(0);}
    }
    public void showControls(){handler.removeCallbacks(hide);controls.setVisibility(VISIBLE);controls.setAlpha(1f);scheduleHide();}
    private void scheduleHide(){handler.removeCallbacks(hide);handler.postDelayed(hide,2600);}
    private void toggle(){if(video.isPlaying())video.pause();else video.start();play.setText(video.isPlaying()?"❚❚":"▶");scheduleHide();}
    private void seekBy(int ms){video.seekTo(Math.max(0,Math.min(video.getDuration(),video.getCurrentPosition()+ms)));showControls();}
    private TextView action(String s,OnClickListener l){TextView t=label(s);t.setTextSize(18);t.setGravity(Gravity.CENTER);t.setBackground(circle());t.setOnClickListener(l);return t;}
    private TextView label(String s){TextView t=new TextView(getContext());t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(13);t.setPadding(dp(8),dp(6),dp(8),dp(6));return t;}
    private LinearLayout.LayoutParams buttonParams(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(62),dp(54));p.setMargins(dp(6),0,dp(6),0);return p;}
    private GradientDrawable circle(){GradientDrawable g=new GradientDrawable();g.setColor(0x66000000);g.setShape(GradientDrawable.OVAL);return g;}
    private GradientDrawable overlayBackground(){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x44000000,0x00000000,0x55000000});return g;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private static String format(int ms){int total=Math.max(0,ms/1000);return String.format(Locale.US,"%02d:%02d",total/60,total%60);}
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();handler.removeCallbacksAndMessages(null);}
}
