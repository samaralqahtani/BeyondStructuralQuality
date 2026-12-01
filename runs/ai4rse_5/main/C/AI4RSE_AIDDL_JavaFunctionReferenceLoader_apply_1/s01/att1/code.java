public Term apply(Term args) {
	Term init = args.get(InitKey);
	Term config = args.get(ConfigKey);
	SymbolicTerm name = args.get(Name).asSym();
	Term moduleTerm = args.get(Module);
	String className = args.get(JavaClass).toString();

	try {
		Function function = createFunction(className);
		configureFunction(function, config);
		initializeFunction(function, init);

		SymbolicTerm uri = createUri(name, moduleTerm);
		this.fReg.addFunction(uri, function);
		return Term.fref(uri, this.fReg);
	} catch (ReflectiveOperationException e) {
		throw createLoadingException(className, e);
	}
}

private Function createFunction(String className)
		throws ReflectiveOperationException {
	return Class.forName(className)
			.asSubclass(Function.class)
			.getConstructor()
			.newInstance();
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

private SymbolicTerm createUri(SymbolicTerm name, Term module) {
	return module == null ? name : name.concat(module.asSym());
}

private IllegalStateException createLoadingException(
		String className,
		ReflectiveOperationException exception) {
	Throwable cause = exception;
	if (exception instanceof InvocationTargetException) {
		cause = ((InvocationTargetException) exception).getTargetException();
	}
	return new IllegalStateException(
			"Unable to load Java function: " + className,
			cause);
}