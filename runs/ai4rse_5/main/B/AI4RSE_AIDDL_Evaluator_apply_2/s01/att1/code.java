public Term apply(Function f, Term arg) {
	return f.apply(apply(arg));
}