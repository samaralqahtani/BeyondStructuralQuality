public Term apply(Term args) {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);
    
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    String className = javaClass.toString();
    
    try {
        Class<?> serviceClass = Class.forName(className);
        @SuppressWarnings("unchecked")
        Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
        Function function = constructor.newInstance();
        
        if (config != null && (function instanceof ConfigurableFunction)) {
            ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
        }
        
        if (init != null && (function instanceof InitializableFunction)) {
            ((InitializableFunction) function).initialize(init);
        }

        SymbolicTerm uri = name;
        if (module != null) {
            uri = name.asSym().concat(module.asSym());
        }
        this.fReg.addFunction(uri, function);
        
        FunctionReferenceTerm functionRef = Term.fref(uri, fReg);
        return functionRef;
    } catch (Exception e) {
        handleException(e);
        return null;
    }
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