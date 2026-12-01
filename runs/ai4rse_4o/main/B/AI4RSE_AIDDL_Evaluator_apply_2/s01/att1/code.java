public Term apply(Function f, Term arg) {
    Term evaluatedArg = apply(arg);
    return f.apply(evaluatedArg);
}