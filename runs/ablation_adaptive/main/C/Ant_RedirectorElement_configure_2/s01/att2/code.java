public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }
    dieOnCircularReference();
    configureRedirector(redirector);
    configureMappers(redirector, sourcefile);
    configureFilterChains(redirector);
    configureEncodings(redirector);
}

private void configureRedirector(Redirector redirector) {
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

private void configureMappers(Redirector redirector, String sourcefile) {
    configureMapper(redirector, sourcefile, inputMapper, "input");
    configureMapper(redirector, sourcefile, outputMapper, "output");
    configureMapper(redirector, sourcefile, errorMapper, "error");
}

private void configureMapper(Redirector redirector, String sourcefile, Mapper mapper, String type) {
    if (mapper != null) {
        String[] targets = mapFileName(mapper, sourcefile);
        if (targets != null && targets.length > 0) {
            if ("input".equals(type)) {
                redirector.setInput(toFileArray(targets));
            } else if ("output".equals(type)) {
                redirector.setOutput(toFileArray(targets));
            } else if ("error".equals(type)) {
                redirector.setError(toFileArray(targets));
            }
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