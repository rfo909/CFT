# Introduction

*2026-12-13 RFO*

## "FP-like"

Creating a new language for "functional-like" programming, imperative style. The language is (as CFT) about defining functions, using files as name spaces, and not least, to reuse both system functions and library code.

The design was inspired by the "pure core, imperative shell" pattern, where the key idea is to have a set of pure functions calling each other, and operating as a predictable "transformer". This means for a given set ofinput parameters, the result should always be the same.

In order for the pure code to fetch data, perform updates and so on, it returns a "Request-object" to the shell, which (1) executes the action, and then (2) either calls the same function again, with an extended parameter set, or calls another pure function.

The central points are

- predictability
- testability

Testability follows from the same underpinning that provides predictability:

- pure code can not ingest data from external world and act on them

### Extensions

The language will be using imperative style all over. This is based on readability, and the fact that the above guarantee doesn't depend on "FP" syntax.

The functions will have local variables as needed.

It uses normal iteration, CFT style.

There will be classes, and objects of these with inner state. Lambdas and closures as in CFT. 

Functions are free to modify input parameters, as well as returning arbitrary structures.

Immutability is not considered important at any level. When calling a function with an object, if that function modifies the object, that is in traditional FP considered a "side effect". Here it is perfectly okay, and considered a valid way of returning data.

Exceptions are allowed, and considered a repeatable and valid result, from the standpoint of purity.

Logging is supported throughout all code, because strictly speaking only inputs from the environment may affect the computations, and with it predictability of code execution. 

The code operates in two major modes: "PIRE" and "DO" ...

### Predictability

In order for code to be a predictable "transformer" of data the pure functions can not ingest data from the environment. 

But after some thought, a two-mode runtime was born.

Also, in order to use the existing CFT code, we assume that functions not identifies as either "PURE" or "DO", are "possibly-pure".

All impurity in CFT comes from the system object member functions. 

When pure code decides it needs to interact with the environment, it does this via "DO" functions. 

### DO-functions

The semantics of a pure function calling a DO-function is as follows:

1. The runtime swithces temporarily into "DO-mode", then executes the DO-function, in the same way it calls any other CFT function
2. Parameters to DO-functions are copies, not pointers, so a DO-function can not mess up data in pure code 

Logically, DO-functions represent a *time-delayed* parameter, retroactively added to the parameter list of the pure function.

### Testability?

Isolating I/O into a special kind of function means we can create mockups for these, when running tests. Such mockups can then return static data. This in turn makes the pure functions predictable.

This is no different from creating the data structures needed for the ordinary parameters of a pure function. 

Key is that pure code only ever works with data, completely disconnected from the source, and is not allowed to call functionality that is marked as "tainted". 

Requiring the use of special functions ("DO") means a single intercept point for mockups.

# Presumed pure vs Tainted

When adapting CFT to a two-mode paradigm of pure versus impure, and reusing existing code base, we need to tag all system objects member functions that access the system or environment, with a *tainted* flag.

The existing CFT script code base is presumed pure, which means we can call such functions from "pure" functions. This assumptions holds up until trying to invoke an object member function that is marked as *tainted*, which generates an error.

When defining new functions, we may add a modifier to the function, identifying it as a "PURE" function or a "DO" function. 

To enter "pure mode" then follows from calling a pure function.

"Pure mode" has the following restrictions:

- a pure function can call a DO-function
- a DO-function can not call a pure function
- a pure function can call any ordinary CFT function; the call context inherits the "pure mode" flag, which restricts access to tainted member functions of system objects. This means it is okay to call a function that intends to read from file, but at the moment it does, an exception is thrown.
- DO-functions also can not call other DO-functions, in order to make them as basic as possible, with regard to mockups.

# CFT extensions

### Standard-mode

CFT code invoked from the shell, runs in "standard-mode". This means everything works as before. See class rf.configtool.main.FPMode.java.

### Pure mode

Defining a pure function, and calling it, invokes "pure-mode", which is a call tree flag, and which blocks access to tainted functionality. It can freely call DO-functions to obtain data, as well as do writes and updates.

### DO-mode

Defining and calling a DO-function, invokes "DO-mode", which also travels along the call tree, and has two limitations, as explained previously.

- it can not call other DO-functions
- it can not call pure functions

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

The goal is to get up and running quickly, and get hands-on experience with how taint, PURE and DO really works. 

### TODO

- Modify CFT, introduce a flag for  "fp-taint" on all system functions
- Add support for PURE and DO functions
- Create runtime check preventing PURE code from calling tainted functions

### Dir and File

Note that Dir and File objects are pure, with probably just a single member function .name being pure. 

Since Dir.sub() acts differently when a directory exists, versus not, it is tainted. In order for 
pure code to work with paths, it must do so using strings. It may in turn wrap the string as
a File or Dir object, for readability and type checks, as well as for calling DO functions,
which enjoy the full capabilities of these objects.

### Date and Duration

Also note that a Date instance may be pure, offering functions for analyzing and formatting, as well
as creating new dates using the Duration inner object. But creating a Date object is tainted, as it
by default creates one with current date and time, which is impure.

We may want to move Duration out from Date, and make a second Date() function (ObjGlobal) that creates
a static date, like 1900-01-01 etc.

### Classes

Classes are functions that return a dictionary with a name, which acts as the type, inner state and
lambdas turned closures. A class is a "standard-mode" data object, so neither pure nor tainted. 

Also note that lambdas can not be cloned in CFT, making class instance objects forbidden as DO parameters, 
but not as DO return values. This is because DO function parameters are copied, to prevent unexpected mods
in the pure environment.

### Exceptions

The global error() function is fully supported.

### Expressions

SpawnProcess is forbidden.

