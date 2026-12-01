public Term apply(Function f, Term arg) {
    Term evaluatedArgument = apply(arg);
    return f.apply(evaluatedArgument);
}