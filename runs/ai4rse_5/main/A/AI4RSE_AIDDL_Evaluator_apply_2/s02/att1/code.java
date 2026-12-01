public Term apply(Function function, Term argument) {
    Term result = apply(argument);
    return function.apply(result);
}