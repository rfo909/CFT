package rf.configtool.main;

/**
 * Every Ctx has an "functional" mode, which is inherited down the call chain
 * (ctx.sub()). See Functional.md file.
 */
public class FPMode {
    private static final int MODE_STANDARD = 0;
    private static final int MODE_PURE = 1;
    private static final int MODE_DO = 2;

    private int mode;

    /**
     * Default mode: MODE_STANDARD
     */
    public FPMode() {
        mode=MODE_STANDARD;
    }

    public FPMode (boolean pure) {
        mode=pure ? MODE_PURE : MODE_DO;
    }

    public boolean isStandardMode() {return mode==MODE_STANDARD;}
    public boolean isPureMode() {return mode==MODE_PURE;}
    public boolean isDoMode() {return mode==MODE_DO;}

    public String toString() {
        return "FPDetails:" + (isStandardMode()? " MODE_STANDARD": "") + (isPureMode()? " MODE_PURE": "") + (isDoMode()? " DO-MODE": "");
    }


}
