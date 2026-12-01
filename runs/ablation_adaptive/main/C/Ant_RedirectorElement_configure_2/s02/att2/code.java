public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    configureRedirectorOptions(redirector);
    configureRedirectorMappers(redirector, sourcefile);
    configureRedirectorFilterChains(redirector);
    configureRedirectorEncodings(redirector);
}

private void configureRedirectorOptions(Redirector redirector) {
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

private void configureRedirectorMappers(Redirector redirector, String sourcefile) {
    if (inputMapper != null) {
        configureMapper(redirector, inputMapper, sourcefile, true);
    }
    if (outputMapper != null) {
        configureMapper(redirector, outputMapper, sourcefile, false);
    }
    if (errorMapper != null) {
        configureMapper(redirector, errorMapper, sourcefile, false);
    }
}

private void configureMapper(Redirector redirector, Mapper mapper, String sourcefile, boolean isInput) {
    String[] targets = null;
    try {
        targets = mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException enPeaEx) {
        if (sourcefile != null) {
            throw enPeaEx;
        }
    }
    if (targets != null && targets.length > 0) {
        if (isInput) {
            redirector.setInput(toFileArray(targets));
        } else {
            redirector.setOutput(toFileArray(targets));
        }
    }
}

private void configureRedirectorFilterChains(Redirector redirector) {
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

private void configureRedirectorEncodings(Redirector redirector) {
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