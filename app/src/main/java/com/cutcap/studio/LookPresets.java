package com.cutcap.studio;

/** Color transformations shared by the GPU export/preview and approximate thumbnail swatches. */
final class LookPresets {
    static final String[] NAMES={"Original","Mono","Noir","Warm","Cool","Punch","Faded","Sepia","Cinema","Golden Hour","Blue Hour","Pastel","Vintage","Emerald","Night","Rose"};
    // sat, contrast, red, green, blue, red offset, green offset, blue offset
    static final float[][] DATA={
        {1,1,1,1,1,0,0,0},
        {0,1,1,1,1,0,0,0},
        {0,1.30f,1,1,1,-.025f,-.025f,-.025f},
        {1.08f,1.04f,1.13f,1.02f,.84f,.015f,0,-.01f},
        {1.04f,1.04f,.86f,1.01f,1.15f,0,.005f,.014f},
        {1.36f,1.18f,1,1,1,0,0,0},
        {.68f,.75f,1,1,1,.025f,.025f,.025f},
        {.15f,.91f,1.17f,.98f,.71f,.052f,.024f,-.018f},
        {.78f,1.21f,1.07f,.99f,.82f,-.01f,.015f,.035f},
        {1.20f,1.05f,1.19f,1.04f,.75f,.050f,.02f,-.012f},
        {.82f,1.11f,.77f,.98f,1.29f,-.018f,.014f,.051f},
        {.71f,.80f,1.10f,1.07f,1.08f,.035f,.035f,.042f},
        {.74f,.91f,1.12f,1.04f,.85f,.04f,.016f,-.01f},
        {.88f,1.10f,.86f,1.13f,.92f,-.01f,.035f,0},
        {.82f,1.24f,.78f,.86f,1.14f,-.043f,-.035f,.008f},
        {.91f,.90f,1.16f,.94f,1.03f,.049f,.005f,.022f}
    };
    static int index(String name){for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(name))return i;return 0;}
    // column-major RGBA matrix (GL). Strength is a true interpolation with identity.
    static float[] gl(String name,int strength){
        float[] d=DATA[index(name)];float s=d[0],c=d[1],f=Math.max(0,Math.min(100,strength))/100f;
        float[] m=new float[16];m[15]=1;float[] luma={.2126f,.7152f,.0722f};
        for(int row=0;row<3;row++){
            for(int col=0;col<3;col++){float value=c*d[2+row]*(luma[col]*(1-s)+(row==col?s:0));m[col*4+row]=(row==col?1-f:0)+value*f;}
            m[12+row]=((.5f-.5f*c)*d[row+2]+d[row+5])*f;
        }
        return m;
    }
    static float[] thumbnail(String name,int strength){
        float[] g=gl(name,strength);float[] r=new float[20];
        for(int row=0;row<4;row++){for(int col=0;col<4;col++)r[row*5+col]=g[col*4+row];r[row*5+4]=row==3?0:g[12+row]*255; r[row*5+3]=row==3?1:0;}
        return r;
    }
}
