public Term apply(Function f, Term arg) {
    Term appliedArg = this.apply(arg);
    return f.apply(appliedArg);
}