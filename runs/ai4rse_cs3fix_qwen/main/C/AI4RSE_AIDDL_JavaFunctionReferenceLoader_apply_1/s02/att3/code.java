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
            uri = name.concat(module);
        }
        
        this.fReg.addFunction(uri, function);
        
        FunctionReferenceTerm functionRef = Term.fref(uri, fReg);
        return functionRef;
    } catch (InvocationTargetException e) {
        Throwable targetException = e.getTargetException();
        targetException.printStackTrace();
        e.printStackTrace();
        System.exit(1);
    } catch (Exception e) {
        e.printStackTrace();
        System.exit(1);
    }
    
    return null;
}