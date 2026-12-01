public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    setBooleanValues(redirector);
    setPropertyValues(redirector);
    setMapperValues(redirector, sourcefile);
    setFilterChains(redirector);
    setEncodingValues(redirector);
}

private void setBooleanValues(Redirector redirector) {
    if (alwaysLog != null) {
        redirector.setAlwaysLog(alwaysLog.booleanValue());
    }
    if (logError != null) {
        redirector.setLogError(logError.booleanValue());
    }
    if (append != null) {
        redirector.setAppend(append.booleanValue());
    }
    if (createEmptyFiles != null) {
        redirector.setCreateEmptyFiles(createEmptyFiles.booleanValue());
    }
    if (logInputString != null) {
        redirector.setLogInputString(logInputString.booleanValue());
    }
}

private void setPropertyValues(Redirector redirector) {
    if (outputProperty != null) {
        redirector.setOutputProperty(outputProperty);
    }
    if (errorProperty != null) {
        redirector.setErrorProperty(errorProperty);
    }
    if (inputString != null) {
        redirector.setInputString(inputString);
    }
}

private void setMapperValues(Redirector redirector, String sourcefile) {
    if (inputMapper != null) {
        setMapper(redirector::setInput, inputMapper, sourcefile);
    }
    if (outputMapper != null) {
        setMapper(redirector::setOutput, outputMapper, sourcefile);
    }
    if (errorMapper != null) {
        setMapper(redirector::setError, errorMapper, sourcefile);
    }
}

private void setMapper(Consumer<File[]> setter, Mapper mapper, String sourcefile) {
    String[] targets = null;
    try {
        targets = mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
    }
    if (targets != null && targets.length > 0) {
        setter.accept(toFileArray(targets));
    }
}

private void setFilterChains(Redirector redirector) {
    if (inputFilterChains.size() > 0) {
        redirector.setInputFilterChains(inputFilterChains);
    }
    if (outputFilterChains.size() > 0) {
        redirector.setOutputFilterChains(outputFilterChains);
    }
    if (errorFilterChains.size() > 0) {
        redirector.setErrorFilterChains(errorFilterChains);
    }
}

private void setEncodingValues(Redirector redirector) {
    if (inputEncoding != null) {
        redirector.setInputEncoding(inputEncoding);
    }
    if (outputEncoding != null) {
        redirector.setOutputEncoding(outputEncoding);
    }
    if (errorEncoding != null) {
        redirector.setErrorEncoding(errorEncoding);
    }
}