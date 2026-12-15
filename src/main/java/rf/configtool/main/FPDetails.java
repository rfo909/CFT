package rf.configtool.main;

import rf.configtool.lexer.TokenStream;

/**
 * 2026-12
 *
 * Adding experimental support for PURE and DO functions, for testing out an
 * "FP-like" language, see Functional.md
 */
public class FPDetails {

    private String name;

    private boolean isPure;
    private boolean isDo;

    public boolean isPureFunction() {
        return isPure;
    }

    public boolean isDoFunction() {
        return isDo;
    }

    public String getName() {
        return name;
    }

    public FPDetails(TokenStream ts) throws Exception {
        ts.matchStr("/", "expected '/'");
        this.isPure=false;
        this.isDo=false;
        if (ts.matchStr("PURE")) {
            this.isPure=true;
        } else if (ts.matchStr("DO")) {
            this.isDo=true;
        } else {
            throw new SourceException(ts.getCurrLoc(), "Expected /PURE or /DO");
        }
        name=ts.matchIdentifier("/PURE|DO ... - expected name");
    }

    public String toString() {
        return "FPDetails:" + (isPure? " PURE": "") + (isDo? " DO": "");
    }
}
