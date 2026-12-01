public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    setBooleanProperty(alwaysLog, redirector::setAlwaysLog);
    setBooleanProperty(logError, redirector::setLogError);
    setBooleanProperty(append, redirector::setAppend);
    setBooleanProperty(createEmptyFiles, redirector::setCreateEmptyFiles);

    setStringProperty(outputProperty, redirector::setOutputProperty);
    setStringProperty(errorProperty, redirector::setErrorProperty);
    setStringProperty(inputString, redirector::setInputString);
    setBooleanProperty(logInputString, redirector::setLogInputString);

    configureMapper(inputMapper, sourcefile, redirector::setInput);
    configureMapper(outputMapper, sourcefile, redirector::setOutput);
    configureMapper(errorMapper, sourcefile, redirector::setError);

    setFilterChains(inputFilterChains, redirector::setInputFilterChains);
    setFilterChains(outputFilterChains, redirector::setOutputFilterChains);
    setFilterChains(errorFilterChains, redirector::setErrorFilterChains);

    setStringProperty(inputEncoding, redirector::setInputEncoding);
    setStringProperty(outputEncoding, redirector::setOutputEncoding);
    setStringProperty(errorEncoding, redirector::setErrorEncoding);
}

private void setBooleanProperty(Boolean property, Consumer<Boolean> setter) {
    if (property != null) {
        setter.accept(property);
    }
}

private void setStringProperty(String property, Consumer<String> setter) {
    if (property != null) {
        setter.accept(property);
    }
}

private void configureMapper(Mapper mapper, String sourcefile, Consumer<File[]> setter) {
    if (mapper != null) {
        try {
            String[] targets = mapper.getImplementation().mapFileName(sourcefile);
            if (targets != null && targets.length > 0) {
                setter.accept(toFileArray(targets));
            }
        } catch (NullPointerException e) {
            if (sourcefile != null) {
                throw e;
            }
        }
    }
}

private void setFilterChains(List<FilterChain> filterChains, Consumer<List<FilterChain>> setter) {
    if (!filterChains.isEmpty()) {
        setter.accept(filterChains);
    }
}