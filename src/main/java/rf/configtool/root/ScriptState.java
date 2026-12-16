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

package rf.configtool.root;

import java.util.ArrayList;
import java.util.List;

import rf.configtool.main.*;
import rf.configtool.main.Runtime;
import rf.configtool.main.runtime.Value;

public class ScriptState {
    private String scriptName;
    private ObjGlobal objGlobal;
    
    // Default state
    public ScriptState(ObjGlobal objGlobal) throws Exception {
        this(null, objGlobal);
    }

    public ScriptState(String scriptName, ObjGlobal objGlobal) throws Exception {
        this.scriptName = (scriptName == null ? "" : scriptName);

        this.objGlobal = objGlobal;
        if (scriptName != null) {
            objGlobal.loadCode(scriptName);
        }
    }

    public String getScriptName() {
        return scriptName;
    }

    public void updateName (String newName) {
        scriptName=newName;
    }
    
    public ObjGlobal getObjGlobal() {
        return objGlobal;
    }
    
    public Value invokeFunction (Stdio stdio, CFTCallStackFrame caller, String func, List<Value> params, Ctx ctx) throws Exception {

        FunctionBody codeLines=objGlobal.getCurrScriptCode().getFunctionBody(func);
        if (codeLines==null) throw new Exception("Unknown symbol '" + func + "'");

        // Functional considerations (2026-12 RFO) - copy from ExprLookupOrCall
        FPMode currentFPMode = ctx.getFPMode();
        FPDetails functionFPDetails = codeLines.getFPDetails();  // null if not defined

        // Must also decide the FPMode to run the function under
        FPMode targetFPMode = currentFPMode;

        if (functionFPDetails != null) {
            if (functionFPDetails.isDoFunction()) targetFPMode=new FPMode(false);
            else if (functionFPDetails.isPureFunction()) targetFPMode=new FPMode(true);
        }

        // Check for invalid transitions
        if (currentFPMode.isPureMode() && targetFPMode.isDoMode()) {
            // valid transtion, must copy parameters
            List<Value> copiedValues=new ArrayList<Value>();
            for (Value x : params) {
                copiedValues.add(x.createClone(ctx));
            }
            params=copiedValues;
        } else if (currentFPMode.isDoMode() && targetFPMode.isPureMode()) {
            throw new Exception("in DO-mode: can not call PURE function");
        } else if (currentFPMode.isDoMode() && targetFPMode.isDoMode()) {
            throw new Exception("in DO-mode: can not call DO-function");
        }


      // execute code line
      Runtime rt=new Runtime(objGlobal);
      Value v = rt.processFunction(stdio, caller, codeLines, new FunctionState(func,params), targetFPMode);
      return v;

    }


}
