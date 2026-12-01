public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();
    configureOptions(redirector);
    configureMappings(redirector, sourcefile);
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

private void configureMappings(Redirector redirector, String sourcefile) {
    configureInputMapping(redirector, sourcefile);
    configureOutputMapping(redirector, sourcefile);
    configureErrorMapping(redirector, sourcefile);
}

private void configureInputMapping(Redirector redirector, String sourcefile) {
    String[] targets = mapTargets(inputMapper, sourcefile);
    if (hasTargets(targets)) {
        redirector.setInput(toFileArray(targets));
    }
}

private void configureOutputMapping(Redirector redirector, String sourcefile) {
    String[] targets = mapTargets(outputMapper, sourcefile);
    if (hasTargets(targets)) {
        redirector.setOutput(toFileArray(targets));
    }
}

private void configureErrorMapping(Redirector redirector, String sourcefile) {
    String[] targets = mapTargets(errorMapper, sourcefile);
    if (hasTargets(targets)) {
        redirector.setError(toFileArray(targets));
    }
}

private String[] mapTargets(Mapper mapper, String sourcefile) {
    if (mapper == null) {
        return null;
    }

    try {
        return mapper.getImplementation().mapFileName(sourcefile);
    } catch (NullPointerException exception) {
        if (sourcefile != null) {
            throw exception;
        }
        return null;
    }
}

private boolean hasTargets(String[] targets) {
    return targets != null && targets.length > 0;
}

private void configureFilterChains(Redirector redirector) {
    if (!inputFilterChains.isEmpty()) {
        redirector.setInputFilterChains(inputFilterChains);
    }
    if (!outputFilterChains.isEmpty()) {
        redirector.setOutputFilterChains(outputFilterChains);
    }
    if (!errorFilterChains.isEmpty()) {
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