public Term apply(Function f, Term arg) {
    if (f == null) {
        throw new IllegalArgumentException("Function cannot be null");
    }
    
    Term evaluatedArg = this.apply(arg);
    return f.apply(evaluatedArg);
}