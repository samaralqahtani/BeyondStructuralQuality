public Term apply(Function f, Term arg) {
    Term processedArg = this.apply(arg);
    return f.apply(processedArg);
}