public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();
    configureOptions(redirector);
    configureProperties(redirector);
    configureMappers(redirector, sourcefile);
    configureFilterChains(redirector);
    configureEncodings(redirector);
}

private void configureOptions(Redirector redirector) {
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

private void configureProperties(Redirector redirector) {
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

private void configureMappers(Redirector redirector, String sourcefile) {
    File[] inputFiles = mapFiles(inputMapper, sourcefile);
    if (inputFiles != null) {
        redirector.setInput(inputFiles);
    }

    File[] outputFiles = mapFiles(outputMapper, sourcefile);
    if (outputFiles != null) {
        redirector.setOutput(outputFiles);
    }

    File[] errorFiles = mapFiles(errorMapper, sourcefile);
    if (errorFiles != null) {
        redirector.setError(errorFiles);
    }
}

private File[] mapFiles(Mapper mapper, String sourcefile) {
    if (mapper == null) {
        return null;
    }

    String[] targets = null;
    try {
        targets = mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException ex) {
        if (sourcefile != null) {
            throw ex;
        }
    }

    if (targets == null || targets.length == 0) {
        return null;
    }
    return toFileArray(targets);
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