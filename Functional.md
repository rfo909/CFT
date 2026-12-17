# Introduction

*2026-12-17 RFO*

## "FP-like"

CFT was almost "functional", as its code is all about functions, with no global variables,
apart from the Db2 database, and of course the system functions that operate on external 
state, mostly files and directories.

Having CFT be functionally oriented, has so far meant that there is no risk involved calling
any function from the library of script files (source files function as name spaces), unless
interacting with Db2, which is fairly little used, mostly for system settings, remembering
current project, topic, remote servers, usernames etc.

But CFT code frequently works with files, directories and dates.

## Imperative 

First of all, there is no contradiction between imperative code with local variables inside
functions, as long as nobody else can modify those variables. 

Furthermore, there is a cost to having immutable data structures, not least in terms of
complexity "behind the scenes", so I descided to skip that as well. This means the code 
inside functions must (as is normal in imperative languages) know what those functions do,
possibly altering the input data as well as returning something.

The point is *predictability*, not strict rules about how to get there.

There will also be stateful objects, like dictionaries, lists and classes. CFT has no
"class fields" that in essence as global. 

CFT also has lambdas and closures, and there is no reason to change this.


## Dynamic input

Predictability is when every time we call a function with some parameters, it returns the
same output. Whether it does this in form of a classic return value, by modifying the input
data, or throwing an exception, doesn't matter.

In order to reach this goal, we block the "pure" functions from reading data from the environment.

That's it. Code that can not be influenced by external factors, which includes both random
generators and system time, depends only on the parameters and the code. 

### But ...

Programs need to interact with databases, file systems, other servers, in order to do anything
useful.

My design was initially inspired by "pure core, imperative shell". The initial thought was that the
shell part handles the environment, and the core is the decision maker. Whenever it decides, from
data, that it needs to load something (or write/update something), it would return to the shell,
with an "instruction" of what to do, and then be called again, with the additional data.

In practice, call stacks might be deep, and the "solution" of passing data all the way through
multiple function calls, to provide something needed deep inside, is messy and puts a mental
load on the programmer. 

From this a concept of a "two-mode" system grew. 

## PURE vs DO

CFT is extended into creating functions of two types, "pure" and "do".

A pure function is one which does not interact with the outside world, other than logging and
print to screen, neither of which affect decisions made by pure code.

A do-function on the other hand, is one whose purpose is to interact with the environment.

Pure functions call do-functions when they need to fetch data or do write/update.

Do-functions are NOT allowed to call pure functions, nor are they allowed to call other
do-functions. The reason for the latter is complexity in testing.

The point of a special kind of function ("DO") to access the environment, when reading
stuff from anywhere, it has to return a data structure. This keeps the pure code
independent of the source of data.

Do-functions can thus be implemented returning static data, which means our
layer of do-functions is where we create mockups for testing.

## CFT library 

CFT has an extensible library of code, which we want to use. It is not written to be
particularly FP-oriented, and will frequently access files etc.

In order to do so, CFT is modified into having a current "run-mode", which is one of
the following:

1. Standard-mode
2. Pure mode
3. Do-mode

The CFT interactive shell runs in Standard-mode. This means CFT works as before this
addition. 

The change matters when we define a pure function, and calls it. 

Doing so changes the run mode to pure. The run-mode travels along all calls (Ctx object), 
so that all code running knows the mode. 

### Taint

In order to protect pure mode against interacting with the environment, a concept of "taint"
is added, as all CFT code eventually ends up calling system object member functions. These
are written in Java, and are organized into system objects, such as File, Dir and many others.

As of now, CFT contains a total of *635* such member functions, of which *192* have been marked as "tainted",
that is, they are not allowed in pure mode. 

This makes it safe calling CFT library code, so long as the CFT functions being called
don't try to run tainted system functions. 

In addition to adding taint, we also let some functions execute differently, depending
on run mode. The global Date() function normally returns a Date object with the current
date and time, but in pure mode, it instead returns a static date and time. 

Also note that even if the pure code can not create a certain system object, it may still be
allowed to call untainted functions inside it, since such objects may be passed in
as parameters, or be return values from do-functions.

## Do-functions

When in pure mode, calling do-functions is perfectly valid, but we must prevent accidental
and unwanted side effects from the do-functions, so all call parameters are cloned.

Calling a do-function switches current mode to do-mode. In this mode we can call all CFT
library code without restrictions, but calling either pure functions or other do-functions, 
directly or indirectly, is forbidden.

## Testability with do-functions

In order to test code in a repeatable fashion, in addition to creating static data for
the initial parameters to the top-level pure functions, we must also create static data for
the do-functions that are called by the pure code.

Logically, do-functions can be seen as providing "time-delayed" input parameters, which travel
along the call chain to the place where the do-function was called, simply because they
provide pure data.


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

### Dir and File

Note that Dir and File objects are pure, with probably just a single member function name() being pure. 

Since Dir.sub() acts differently when a directory exists, versus not, it is tainted. In order for 
pure code to work with paths, it must do so using strings. It may in turn wrap the string as
a File or Dir object, for readability and type checks, as well as for calling DO functions,
which enjoy the full capabilities of these objects.

### Date and Duration

Also note that a Date instance may be pure, offering functions for analyzing and formatting, as well
as creating new dates using the Duration inner object. But creating a Date object is tainted, as it
by default creates one with current date and time, which is impure. 

The solution having the Date() function detect when it is run in a pure mode, and create
a Date object with a static date.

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


# TODO

- Create a mockup mechanism to override DO functions (in same or other script)
- Make CFT classes serializable, by omitting closures/lambdas (class methods),
  preferrably as code that instantiates the class function, then merges
  in the dictionary created by running the code for the synthesizable parts
  of the original object.
