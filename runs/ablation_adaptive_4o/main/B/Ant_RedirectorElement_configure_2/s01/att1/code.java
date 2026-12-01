public void configure(Redirector redirector, String sourcefile) {
    if (isReference()) {
        getRef().configure(redirector, sourcefile);
        return;
    }

    dieOnCircularReference();

    setRedirectorBooleanProperties(redirector);
    setRedirectorStringProperties(redirector);
    setRedirectorMappers(redirector, sourcefile);
    setRedirectorFilterChains(redirector);
    setRedirectorEncodings(redirector);
}

private void setRedirectorBooleanProperties(Redirector redirector) {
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

private void setRedirectorStringProperties(Redirector redirector) {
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

private void setRedirectorMappers(Redirector redirector, String sourcefile) {
    configureMapper(redirector::setInput, inputMapper, sourcefile);
    configureMapper(redirector::setOutput, outputMapper, sourcefile);
    configureMapper(redirector::setError, errorMapper, sourcefile);
}

private void configureMapper(Consumer<File[]> redirectorSetter, Mapper mapper, String sourcefile) {
    if (mapper != null) {
        String[] targets = null;
        try {
            targets = mapper.getImplementation().mapFileName(sourcefile);
        } catch (NullPointerException e) {
            if (sourcefile != null) {
                throw e;
            }
        }
        if (targets != null && targets.length > 0) {
            redirectorSetter.accept(toFileArray(targets));
        }
    }
}

private void setRedirectorFilterChains(Redirector redirector) {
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

private void setRedirectorEncodings(Redirector redirector) {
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