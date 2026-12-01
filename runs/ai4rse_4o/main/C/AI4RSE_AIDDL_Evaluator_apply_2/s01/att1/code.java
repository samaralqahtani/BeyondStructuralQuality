public Term apply(Function f, Term arg) {
    // Apply the function to the evaluated argument
    Term evaluatedArg = apply(arg);
    return f.apply(evaluatedArg);
}