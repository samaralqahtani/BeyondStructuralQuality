public Term apply(Term args) {
	try {
		Function function = createFunction(args.get(JavaClass));
		configureFunction(function, args.get(ConfigKey));
		initializeFunction(function, args.get(InitKey));

		SymbolicTerm uri = createUri(args);
		this.fReg.addFunction(uri, function);
		return Term.fref(uri, this.fReg);
	} catch (ReflectiveOperationException | IllegalArgumentException | SecurityException e) {
		throw new IllegalStateException("Unable to load Java function.", e);
	}
}

private Function createFunction(Term javaClass) throws ReflectiveOperationException {
	Class<? extends Function> functionClass =
			Class.forName(javaClass.toString()).asSubclass(Function.class);
	return functionClass.getConstructor().newInstance();
}

private void configureFunction(Function function, Term config) {
	if (config != null && function instanceof ConfigurableFunction) {
		((ConfigurableFunction) function).configure(
				config.asCollection().getMap(),
				this.fReg);
	}
}

private void initializeFunction(Function function, Term init) {
	if (init != null && function instanceof InitializableFunction) {
		((InitializableFunction) function).initialize(init);
	}
}

private SymbolicTerm createUri(Term args) {
	SymbolicTerm name = args.get(Name).asSym();
	Term module = args.get(Module);
	return module == null ? name : name.concat(module.asSym());
}