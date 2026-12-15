package rf.configtool.main.runtime;

import rf.configtool.main.Ctx;

public abstract class FunctionTainted extends Function {

    @Override
    public boolean isFPTainted() {
        return true;
    }
}
