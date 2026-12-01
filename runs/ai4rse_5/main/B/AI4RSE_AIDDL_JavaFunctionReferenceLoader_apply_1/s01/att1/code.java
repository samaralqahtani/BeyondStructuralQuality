public Term apply(Term args) {
	Term init = args.get(InitKey);
	Term config = args.get(ConfigKey);
	Term moduleTerm = args.get(Module);

	SymbolicTerm name = args.get(Name).asSym();
	SymbolicTerm module = moduleTerm == null ? null : moduleTerm.asSym();
	String className = args.get(JavaClass).toString();

	try {
		Function function = instantiate(className);
		configure(function, config);
		initialize(function, init);

		SymbolicTerm uri = module == null ? name : name.concat(module);
		this.fReg.addFunction(uri, function);
		return Term.fref(uri, this.fReg);
	} catch (InvocationTargetException e) {
		e.getTargetException().printStackTrace();
		return terminate(e);
	} catch (ReflectiveOperationException | IllegalArgumentException | SecurityException e) {
		return terminate(e);
	}
}

private Function instantiate(String className) throws ReflectiveOperationException {
	Class<? extends Function> functionClass =
			Class.forName(className).asSubclass(Function.class);
	Constructor<? extends Function> constructor = functionClass.getConstructor();
	return constructor.newInstance();
}

private void configure(Function function, Term config) {
	if (config != null && function instanceof ConfigurableFunction) {
		((ConfigurableFunction) function).configure(
				config.asCollection().getMap(),
				this.fReg);
	}
}

private void initialize(Function function, Term init) {
	if (init != null && function instanceof InitializableFunction) {
		((InitializableFunction) function).initialize(init);
	}
}

private Term terminate(Exception exception) {
	exception.printStackTrace();
	System.exit(1);
	return null;
}