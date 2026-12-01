public Term apply(Function function, Term argument) {
    Term evaluatedArgument = apply(argument);
    return function.apply(evaluatedArgument);
}