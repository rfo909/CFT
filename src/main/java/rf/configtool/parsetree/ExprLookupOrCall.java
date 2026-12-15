/*
CFT - an interactive programmable shell for automation 
Copyright (C) 2020-2025 Roar Foshaug

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, version 3 of the License.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>
*/

package rf.configtool.parsetree;

import java.util.ArrayList;
import java.util.List;

import rf.configtool.lexer.TokenStream;
import rf.configtool.main.*;
import rf.configtool.main.Runtime;
import rf.configtool.main.runtime.*;

/**
 * Lookup of identifier or call of function
 */
public class ExprLookupOrCall extends ExprCommon {

    private String ident;
    private List<Expr> params=new ArrayList<Expr>();
    
    public ExprLookupOrCall (TokenStream ts) throws Exception {
        super(ts);
        ident=ts.matchIdentifier("expected lookup identifier");
        if (ts.matchStr("(")) {
            boolean comma=false;
            while (!ts.peekStr(")")) {
                if (comma) {
                    ts.matchStr(",", "expected comma");
                }
                params.add(new Expr(ts));
                comma=true;
            }
            ts.matchStr(")", "expected ')' closing param list");
        }
    }
    
    public Value resolve (Ctx ctx) throws Exception {
        List<Value> values=new ArrayList<Value>();
        for (Expr e:params) values.add(e.resolve(ctx));
        
        // Global lookup
        Function f=ctx.getObjGlobal().getFunction(ident);
        if (f != null) return callFunction(f, ctx, values); 
        
        // variable lookup
        Value v=ctx.getVariable(ident);
        if (v != null) {
            if (values.size() > 0) throw new SourceException(getSourceLocation(), "variable lookup '" + ident + "' can not take params");
            return v;
        }
        
        // Code lookup
        ObjGlobal objGlobal=ctx.getObjGlobal();
        FunctionBody codeLines=objGlobal.getCurrScriptCode().getFunctionBody(ident);
        if (codeLines!= null) {

            // identify FP current mode, and any FP restrictions for the function we are about to call

            FPMode currentFPMode=ctx.getFPMode();

            FPDetails functionFPDetails = codeLines.getFPDetails();  // null if not defined

            // Must also decide the FPMode to run the function under

            FPMode targetFPMode = currentFPMode;

            if (functionFPDetails != null) {
                if (functionFPDetails.isDoFunction()) targetFPMode=new FPMode(false);
                else if (functionFPDetails.isPureFunction()) targetFPMode=new FPMode(true);

                //System.out.println("** Calling " + ident + " currentFPMode=" + currentFPMode + " functionFPDetails = " + functionFPDetails);
            }

            // Check for invalid transitions
            if (currentFPMode.isPureMode() && targetFPMode.isDoMode()) {
                // valid transtion, must copy parameters
                //System.out.println("** fpMode PURE -> DO : " + getSourceLocation());
                // make copy of params
                List<Value> copiedValues=new ArrayList<Value>();
                for (Value x : values) {
                    copiedValues.add(x.createClone(ctx));
                }
                values=copiedValues;
            } else if (currentFPMode.isDoMode() && targetFPMode.isPureMode()) {
                throw new SourceException(getSourceLocation(),"in DO-mode: can not call PURE function");
            } else if (currentFPMode.isDoMode() && targetFPMode.isDoMode()) {
                throw new SourceException(getSourceLocation(),"in DO-mode: can not call DO-function");
            }

            // execute code line
            Runtime rt=new Runtime(objGlobal);
            CFTCallStackFrame caller=new CFTCallStackFrame(getSourceLocation(), "Calling " + ident);
            return rt.processFunction(ctx.getStdio(), caller, codeLines, new FunctionState(ident, values), targetFPMode);
        }
        
        throw new SourceException(getSourceLocation(), "unknown symbol '" + ident + "'");
    }
    
    private Value callFunction(Function f, Ctx ctx, List<Value> values) throws Exception {
        FPMode fpMode=ctx.getFPMode();
        if (fpMode.isPureMode()) {
            if (f.isFPTainted()) {
                throw new SourceException(getSourceLocation(), "Pure mode: function is tainted: " + f.getName());
            }
        }
        try {
            return f.callFunction(ctx, values);
        } catch (Exception ex) {
            if (!(ex instanceof CustomException)) {
                throw new SourceException(getSourceLocation(), ex);
            } else {
                throw ex;
            }

        }
    }
}
