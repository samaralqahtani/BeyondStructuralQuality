public Term apply(Function f, Term arg) {
    Term evaluatedArg = this.apply(arg);
    return f.apply(evaluatedArg);
}