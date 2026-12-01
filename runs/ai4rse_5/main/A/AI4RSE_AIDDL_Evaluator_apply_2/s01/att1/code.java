public Term apply(Function function, Term argument) {
    Term appliedArgument = apply(argument);
    return function.apply(appliedArgument);
}