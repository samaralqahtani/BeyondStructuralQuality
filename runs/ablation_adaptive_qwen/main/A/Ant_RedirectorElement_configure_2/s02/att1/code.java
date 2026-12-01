public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    
    configureBooleanProperties(redirector);
    configureStringProperties(redirector);
    configureMapperProperties(redirector, sourcefile);
    configureFilterChainProperties(redirector);
    configureEncodingProperties(redirector);
}

private void configureBooleanProperties(Redirector redirector) {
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

private void configureStringProperties(Redirector redirector) {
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

private void configureMapperProperties(Redirector redirector, String sourcefile) {
    configureInputMapper(redirector, sourcefile);
    configureOutputMapper(redirector, sourcefile);
    configureErrorMapper(redirector, sourcefile);
}

private void configureInputMapper(Redirector redirector, String sourcefile) {
    if (inputMapper != null) {
        String[] inputTargets = getMappedFileNames(inputMapper, sourcefile);
        if (inputTargets != null && inputTargets.length > 0) {
            redirector.setInput(toFileArray(inputTargets));
        }
    }
}

private void configureOutputMapper(Redirector redirector, String sourcefile) {
    if (outputMapper != null) {
        String[] outputTargets = getMappedFileNames(outputMapper, sourcefile);
        if (outputTargets != null && outputTargets.length > 0) {
            redirector.setOutput(toFileArray(outputTargets));
        }
    }
}

private void configureErrorMapper(Redirector redirector, String sourcefile) {
    if (errorMapper != null) {
        String[] errorTargets = getMappedFileNames(errorMapper, sourcefile);
        if (errorTargets != null && errorTargets.length > 0) {
            redirector.setError(toFileArray(errorTargets));
        }
    }
}

private String[] getMappedFileNames(Mapper mapper, String sourcefile) {
    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
        return null;
    }
}

private void configureFilterChainProperties(Redirector redirector) {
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

private void configureEncodingProperties(Redirector redirector) {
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