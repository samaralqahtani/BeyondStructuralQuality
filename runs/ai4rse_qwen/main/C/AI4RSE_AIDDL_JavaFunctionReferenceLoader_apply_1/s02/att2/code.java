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
        Constructor<Function> c = (Constructor<Function>)serviceClass.getConstructor();
        Function f = c.newInstance();
        
        if (config != null && (f instanceof ConfigurableFunction)) {
            ((ConfigurableFunction)f).configure(config.asCollection().getMap(), this.fReg);
        }
        if (init != null && (f instanceof InitializableFunction)) {
            ((InitializableFunction)f).initialize(init);
        }

        SymbolicTerm uri = name;
        if (module != null) {
            uri = name.concat(module);
        }
        this.fReg.addFunction(uri, f);
        
        FunctionReferenceTerm fName = Term.fref(uri, fReg);
        return fName;
    } catch (Exception e) {
        handleException(e);
        return null;
    }
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}