public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    
    configureRedirectorProperties(redirector);
    configureInput(redirector, sourcefile);
    configureOutput(redirector, sourcefile);
    configureError(redirector, sourcefile);
    configureFilterChains(redirector);
    configureEncodings(redirector);
}

private void configureRedirectorProperties(Redirector redirector) {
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
    if (outputProperty != null) {
        redirector.setOutputProperty(outputProperty);
    }
    if (errorProperty != null) {
        redirector.setErrorProperty(errorProperty);
    }
    if (inputString != null) {
        redirector.setInputString(inputString);
    }
    if (logInputString != null) {
        redirector.setLogInputString(logInputString.booleanValue());
    }
}

private void configureInput(Redirector redirector, String sourcefile) {
    if (inputMapper != null) {
        String[] inputTargets = mapFileNames(inputMapper, sourcefile);
        if (inputTargets != null && inputTargets.length > 0) {
            redirector.setInput(toFileArray(inputTargets));
        }
    }
}

private void configureOutput(Redirector redirector, String sourcefile) {
    if (outputMapper != null) {
        String[] outputTargets = mapFileNames(outputMapper, sourcefile);
        if (outputTargets != null && outputTargets.length > 0) {
            redirector.setOutput(toFileArray(outputTargets));
        }
    }
}

private void configureError(Redirector redirector, String sourcefile) {
    if (errorMapper != null) {
        String[] errorTargets = mapFileNames(errorMapper, sourcefile);
        if (errorTargets != null && errorTargets.length > 0) {
            redirector.setError(toFileArray(errorTargets));
        }
    }
}

private String[] mapFileNames(Mapper mapper, String sourcefile) {
    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
        return null;
    }
}

private void configureFilterChains(Redirector redirector) {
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

private void configureEncodings(Redirector redirector) {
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