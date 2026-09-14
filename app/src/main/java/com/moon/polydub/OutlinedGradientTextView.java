package com.moon.polydub;

import android.content.Context;
import android.graphics.*;
import android.widget.TextView;

public final class OutlinedGradientTextView extends TextView {
    private final int startColor,endColor,outlineColor;
    public OutlinedGradientTextView(Context context,int startColor,int endColor,int outlineColor){
        super(context);this.startColor=startColor;this.endColor=endColor;this.outlineColor=outlineColor;
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
        super.onSizeChanged(w,h,oldw,oldh);
        if(w>0)getPaint().setShader(new LinearGradient(0,0,w,0,startColor,endColor,Shader.TileMode.CLAMP));
    }
    @Override protected void onDraw(Canvas canvas){
        if(getLayout()==null){super.onDraw(canvas);return;}
        Paint p=getPaint();Shader gradient=p.getShader();Paint.Style style=p.getStyle();float width=p.getStrokeWidth();int color=p.getColor();
        int save=canvas.save();canvas.translate(getCompoundPaddingLeft(),getExtendedPaddingTop());
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(getResources().getDisplayMetrics().density*2.5f);p.setColor(outlineColor);getLayout().draw(canvas);
        p.setStyle(Paint.Style.FILL);p.setShader(gradient);p.setColor(color);getLayout().draw(canvas);
        canvas.restoreToCount(save);p.setShader(gradient);p.setStyle(style);p.setStrokeWidth(width);p.setColor(color);
    }
}
