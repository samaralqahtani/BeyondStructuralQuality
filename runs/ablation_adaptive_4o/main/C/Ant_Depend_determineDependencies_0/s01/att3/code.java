private void determineDependencies() throws IOException {
    initializeDependencyMaps();

    Hashtable dependencyMap = loadDependencyCache();
    Enumeration classFiles = getClassFiles(destPath).elements();

    processClassFiles(classFiles, dependencyMap);

    if (cache != null && isCacheDirty(dependencyMap)) {
        writeCachedDependencies(dependencyMap);
    }

    determineClasspathDependencies(dependencyMap);
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable loadDependencyCache() throws IOException {
    if (cache == null) return new Hashtable();

    File cacheFile = new File(cache, CACHE_FILE_NAME);
    if (cacheFile.exists()) {
        return readCachedDependencies(cacheFile);
    }
    return new Hashtable();
}

private void processClassFiles(Enumeration classFiles, Hashtable dependencyMap) throws IOException {
    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(info, dependencyMap);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector getDependencyList(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
    if (cache != null && isDependencyCached(info, dependencyMap)) {
        return (Vector) dependencyMap.get(info.className);
    }
    return analyzeDependencies(info, dependencyMap);
}

private boolean isDependencyCached(ClassFileInfo info, Hashtable dependencyMap) {
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    return cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified();
}

private Vector analyzeDependencies(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencyList = new Vector();
    Enumeration dependencies = analyzer.getClassDependencies();
    while (dependencies.hasMoreElements()) {
        String dependency = (String) dependencies.nextElement();
        dependencyList.add(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }

    dependencyMap.put(info.className, dependencyList);
    return dependencyList;
}

private void updateAffectedClassMap(ClassFileInfo info, Vector dependencyList) {
    Enumeration dependencies = dependencyList.elements();
    while (dependencies.hasMoreElements()) {
        String dependentClass = (String) dependencies.nextElement();
        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private boolean isCacheDirty(Hashtable dependencyMap) {
    return !dependencyMap.isEmpty();
}

private void determineClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();

    if (checkPath == null) {
        log("No classpath to check", Project.MSG_DEBUG);
        return;
    }

    classpathDependencies = new Hashtable();
    AntClassLoader loader = null;

    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();

        for (Enumeration keys = dependencyMap.keys(); keys.hasMoreElements();) {
            String className = (String) keys.nextElement();
            processClasspathDependencies(className, dependencyMap, loader, classpathFileCache, nullFileMarker);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependencies(String className, Hashtable dependencyMap, AntClassLoader loader,
                                          Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
    Vector dependencyList = (Vector) dependencyMap.get(className);
    Hashtable dependencies = new Hashtable();
    classpathDependencies.put(className, dependencies);

    Enumeration dependencyEnum = dependencyList.elements();
    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);

        Object classpathFileObject = resolveClasspathFile(loader, classpathFileCache, nullFileMarker, dependency);
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object resolveClasspathFile(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker,
                                    String dependency) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);

    if (classpathFileObject == null) {
        classpathFileObject = nullFileMarker;

        if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);

            if (classURL != null) {
                classpathFileObject = resolveFileFromURL(classURL);
            }
        } else {
            log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        }

        classpathFileCache.put(dependency, classpathFileObject);
    }

    return classpathFileObject;
}

private Object resolveFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);

        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}