public Term apply(Term args) {
		Term javaClass = args.get(JavaClass);
		Term init = args.get(InitKey);
		Term config = args.get(ConfigKey);
		
		SymbolicTerm name = args.get(Name).asSym();
		SymbolicTerm module = args.get(Module).asSym();
		
		String className = javaClass.toString();
		
		try {
			Function f = createFunctionInstance(className);
			
			configureFunctionIfApplicable(f, config);
			initializeFunctionIfApplicable(f, init);

			SymbolicTerm uri = buildFunctionUri(name, module);
			this.fReg.addFunction(uri, f);
			
			FunctionReferenceTerm fName = Term.fref(uri, fReg);
			return fName;
			
		} catch (Exception e) {
			handleException(e);
			return null;
		}
	}

	private Function createFunctionInstance(String className) throws ClassNotFoundException, 
			NoSuchMethodException, InstantiationException, IllegalAccessException, InvocationTargetException {
		Class<?> serviceClass = Class.forName(className);
		@SuppressWarnings("unchecked")
		Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
		return constructor.newInstance();
	}

	private void configureFunctionIfApplicable(Function f, Term config) {
		if (config != null && (f instanceof ConfigurableFunction)) {
			((ConfigurableFunction) f).configure(config.asCollection().getMap(), this.fReg);
		}
	}

	private void initializeFunctionIfApplicable(Function f, Term init) {
		if (init != null && (f instanceof InitializableFunction)) {
			((InitializableFunction) f).initialize(init);
		}
	}

	private SymbolicTerm buildFunctionUri(SymbolicTerm name, SymbolicTerm module) {
		SymbolicTerm uri = name;
		if (module != null) {
			uri = name.concat(module);
		}
		return uri;
	}

	private void handleException(Exception e) {
		if (e instanceof InvocationTargetException) {
			Throwable targetException = ((InvocationTargetException) e).getTargetException();
			targetException.printStackTrace();
		} else {
			e.printStackTrace();
		}
		System.exit(1);
	}