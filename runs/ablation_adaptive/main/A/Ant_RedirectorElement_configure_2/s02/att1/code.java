public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    configureRedirectorProperties(redirector);
    configureRedirectorMappers(redirector, sourcefile);
    configureRedirectorFilterChains(redirector);
    configureRedirectorEncodings(redirector);
}

private void configureRedirectorProperties(Redirector redirector) {
    setBooleanValue(redirector::setAlwaysLog, alwaysLog);
    setBooleanValue(redirector::setLogError, logError);
    setBooleanValue(redirector::setAppend, append);
    setBooleanValue(redirector::setCreateEmptyFiles, createEmptyFiles);
    setBooleanValue(redirector::setLogInputString, logInputString);

    setValue(redirector::setOutputProperty, outputProperty);
    setValue(redirector::setErrorProperty, errorProperty);
    setValue(redirector::setInputString, inputString);
}

private void configureRedirectorMappers(Redirector redirector, String sourcefile) {
    setMapper(redirector::setInput, inputMapper, sourcefile);
    setMapper(redirector::setOutput, outputMapper, sourcefile);
    setMapper(redirector::setError, errorMapper, sourcefile);
}

private void configureRedirectorFilterChains(Redirector redirector) {
    setFilterChain(redirector::setInputFilterChains, inputFilterChains);
    setFilterChain(redirector::setOutputFilterChains, outputFilterChains);
    setFilterChain(redirector::setErrorFilterChains, errorFilterChains);
}

private void configureRedirectorEncodings(Redirector redirector) {
    setValue(redirector::setInputEncoding, inputEncoding);
    setValue(redirector::setOutputEncoding, outputEncoding);
    setValue(redirector::setErrorEncoding, errorEncoding);
}

private void setBooleanValue(Consumer<Boolean> setter, Boolean value) {
    if (value != null) {
        setter.accept(value);
    }
}

private void setValue(Consumer<String> setter, String value) {
    if (value != null) {
        setter.accept(value);
    }
}

private void setMapper(BiConsumer<File[], String> setter, Mapper mapper, String sourcefile) {
    if (mapper != null) {
        String[] targets = mapFileName(mapper, sourcefile);
        if (targets != null && targets.length > 0) {
            setter.accept(toFileArray(targets), sourcefile);
        }
    }
}

private String[] mapFileName(Mapper mapper, String sourcefile) {
    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
        return null;
    }
}

private void setFilterChain(Consumer<List<FilterChain>> setter, List<FilterChain> filterChains) {
    if (filterChains.size() > 0) {
        setter.accept(filterChains);
    }
}