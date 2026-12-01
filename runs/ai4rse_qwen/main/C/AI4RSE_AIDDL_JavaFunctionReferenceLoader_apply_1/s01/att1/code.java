public Term apply(Term args) {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);
    
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    String className = javaClass.toString();
    
    try {
        Function function = createAndConfigureFunction(className, config, init);
        
        SymbolicTerm uri = buildUri(name, module);
        fReg.addFunction(uri, function);
        
        FunctionReferenceTerm functionRef = Term.fref(uri, fReg);
        return functionRef;
    } catch (Exception e) {
        handleException(e);
        return null;
    }
}

private Function createAndConfigureFunction(String className, Term config, Term init) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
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
    
    return function;
}

private SymbolicTerm buildUri(SymbolicTerm name, SymbolicTerm module) {
    if (module != null) {
        return name.asSym().concat(module.asSym());
    }
    return name;
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        Throwable targetException = ((InvocationTargetException) e).getTargetException();
        targetException.printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}