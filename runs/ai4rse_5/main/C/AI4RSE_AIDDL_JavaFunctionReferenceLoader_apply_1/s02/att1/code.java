public Term apply(Term args) {
	Term javaClass = args.get(JavaClass);
	Term init = args.get(InitKey);
	Term config = args.get(ConfigKey);

	SymbolicTerm name = args.get(Name).asSym();
	SymbolicTerm module = args.get(Module).asSym();

	try {
		Function function = createFunction(javaClass.toString());
		configureFunction(function, config);
		initializeFunction(function, init);

		SymbolicTerm uri = createUri(name, module);
		this.fReg.addFunction(uri, function);

		return Term.fref(uri, this.fReg);
	} catch (InvocationTargetException e) {
		e.getTargetException().printStackTrace();
		return abort(e);
	} catch (ReflectiveOperationException | IllegalArgumentException | SecurityException e) {
		return abort(e);
	}
}

private Function createFunction(String className)
		throws ReflectiveOperationException {
	Class<?> functionClass = Class.forName(className);
	Constructor<?> constructor = functionClass.getConstructor();
	return (Function) constructor.newInstance();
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

private SymbolicTerm createUri(SymbolicTerm name, SymbolicTerm module) {
	return module == null ? name : name.concat(module);
}

private Term abort(Exception exception) {
	exception.printStackTrace();
	System.exit(1);
	return null;
}