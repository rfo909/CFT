# Introduction

*2026-12-13 RFO*s

## "FP-like"

Creating a new language for "functional-like" programming, imperative style. The language is (as CFT) about defining functions, using files as name spaces, and not least, to reuse both system functions and library code.

The design was inspired by the "pure core, imperative shell" pattern, where the key idea is to have a set of pure functions calling each other, and operating as a predictable "transformer". This means for a given input parameters, the result should always be the same.

In order for the pure code to fetch data, perform updates and so on, the initial concept was that when a pure function decides it needs to get some data, or update something, it returns a "Request-object" to the shell, which (1) executes the action, and then (2) either calls the same function again, with an extended parameter set, or calls another pure function.

### Extensions to FP

The language will be using imperative style all over. This is based on readability, and the fact that the above guarantee doesn't depend on "FP" syntax.

The functions will have local variables as needed.

It uses normal iteration, CFT style.

There will be classes, and objects of these with inner state. Lambdas and closures as in CFT. 

Functions are free to modify input parameters, as well as returning arbitrary structures.

Immutability is not considered important at any level. When calling a function with an object, if that function modifies the object, that is in traditional FP considered a "side effect". Here it is perfectly valid, and considered a valid way of returning data.

Exceptions are allowed, and considered a repeatable and valid result, from the standpoint of purity.

Logging is supported throughout all code, because strictly speaking only inputs from the environment may affect the computations, and with it predictability of code execution. 

The code operates in two major modes: "pure" and "DO".

### Predictability

In order for code to be a predictable "transformer" of data the pure functions can not ingest data from the environment. 

But after some thought, a two-mode operational mode was born.

Also, in order to use the existing CFT code, we assume that functions not identifies as either "pure" or "DO", are "possibly-pure", which is a dynamic property, related to what the code tries to call.

All impurity in CFT comes from the system object member functions. 

In an application context, a handler receives data from the network say, and passes this on to a pure function for analysis. At some point, it decides it needs to load data from a database. So we create DO-functions for these interactions, and call them from the pure function.

### Two modes

The semantics of a pure function calling a DO-function is as follows:

- The runtime swithces temporarily into "DO-mode", then executes the DO-function, in the same way it calls any other CFT function. 
- Parameters to DO-functions are copies, not pointers, so a DO-function can not mess up the pure mode. 

Logically, DO-functions represent a *time-warped* parameter, retroactively added to the parameter list of the pure function.

### Testability?

Isolating I/O into a special kind of function means we can create mockups for these, when running tests. Such mockups can then return static data. This in turn makes the pure functions predictable.

This is no different from creating the data structures needed for the ordinary parameters of a pure function. 

Key is that pure code only ever works with data, completely disconnected from the source, and is not allowed to call functionality inside system objects that is marked as "tainted". 

Requiring the use of special functions ("DO") means a single intercept point for mockups.

# Presumed pure vs Tainted

When adapting CFT to a two-mode paradigm of pure versus impure, and reusing existing code base, we need to tag all system objects and member functions with a *"tainted"* flag, meaning they are impure.

The existing CFT script code base is presumed pure, which means we can call such functions from "pure" functions. 

In defining new functions, we may add a modifier to the function, identifying it as a "pure" function or a "DO" function. 

To enter "pure mode" then follows from calling a pure function.

"Pure mdoe" has the following restrictions:

- a pure function can call a DO-function
- a DO-function can not call a pure function
- a pure function can call any ordinary CFT function, retaining a flag identifying that we are in "presumed pure mode"
- this mode follows every call down the code tree, and
- it throws an exception when trying to call "tainted" system object member functions.


# CFT extensions

### Standard-mode

CFT code invoked from the shell, runs in "standard-mode". This means everything is allowed, with no checks, as it works today.

### Pure mode

Defining a pure function, and calling it, invokes "pure-mode", which is a call tree flag, and which blocks access to tainted functionality. It can freely call DO-functions, although some restraint will make for simpler tests.

### DO-mode

Defining and calling a DO-function, invokes "DO-mode", which also travels along the call tree, and has one major limitation:

- it can not call other DO-functions

The reason is that in order to be able to write mockups of DO-functions, letting them represent complex call trees makes that task harder.

We may also decide to add a second limitation:

- it can not call pure functions

This is based on the fact that pure functions and DO-functions are opposites. A DO-function is about doing the things pure functions can not. The argument is the same as the above, preventing complex mingling of code in mockable functions.


# Example

```
# Process web request
# --
    P(1) => req
    P(2) => db
    contextId = locateContextId(req)
    context=DO:getContext(contextId)
    user=DO:getUser(context.root.user.userId)
    processUser(user)
/PURE HandleRequest

# Get request session from database
# --
    P(1) => contextId
    ...
/DO getContext

# Get user data from database
# --
    P(1) => userId
    ...
/DO getUser
```



# Conclusions

1. The DO functions perform side effects.
2. With the goal of readability, the DO functions must be written in the same language as the pure function, which ensures using the same data structures as the rest of the code.
3. There is no "shell", just a "standard-mode". CFT is interactive, and functions as a terminal shell, but there is no shell in the meaning from "functional core, imperative shell" concept. It gets distributed into the DO-functions.

# Extending CFT

The goal is to get up and running quickly, and get hands-on experience with how taint and DO really works. 

Modify CFT, introduce a flag for  "fp-taint" on all system functions, and create a runtime exception if pure code calls tainted code that is not a DO.

- Note that the Dir and File objects are pure, but apart from getting the name and path (and Dir of File), all other member functions will be tainted.
- We add syntax for marking a function to be intended as PURE, and we also add a keyword to create DO functions, in order for the pure functions to get access to I/O.
- CFT functions marked neither as pure nor "DO", default to a "standard-mode" with no limitations, but will run in "pure-mode" when called from a pure function.
