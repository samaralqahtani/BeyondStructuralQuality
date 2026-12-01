private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    File cacheFile = setupCacheFile();
    Hashtable<String, Vector<String>> dependencyMap = loadDependencyCache(cacheFile);

    processClassFiles(dependencyMap, cacheFile);

    if (isClasspathCheckEnabled()) {
        determineClasspathDependencies(dependencyMap);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    cacheDirty = false;
}

private File setupCacheFile() {
    if (cache == null) {
        return null;
    }
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    return cacheFile.exists() ? cacheFile : null;
}

private Hashtable<String, Vector<String>> loadDependencyCache(File cacheFile) throws IOException {
    if (cacheFile == null) {
        return new Hashtable<>();
    }
    return readCachedDependencies(cacheFile);
}

private void processClassFiles(Hashtable<String, Vector<String>> dependencyMap, File cacheFile) throws IOException {
    Enumeration<ClassFileInfo> classFiles = getClassFiles(destPath).elements();
    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = classFiles.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(dependencyMap, cacheFile, info);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, File cacheFile, ClassFileInfo info) throws IOException {
    Vector<String> dependencyList = null;

    if (cacheFile != null && cacheFile.lastModified() > info.absoluteFile.lastModified()) {
        dependencyList = dependencyMap.get(info.className);
    }

    if (dependencyList == null) {
        dependencyList = analyzeDependencies(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }

    return dependencyList;
}

private Vector<String> analyzeDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> dependencies = analyzer.getClassDependencies();
    while (dependencies.hasMoreElements()) {
        String dependency = dependencies.nextElement();
        dependencyList.add(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClassMap(ClassFileInfo info, Vector<String> dependencyList) {
    for (String dependentClass : dependencyList) {
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.computeIfAbsent(dependentClass, k -> new Hashtable<>());
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private boolean isClasspathCheckEnabled() {
    return getCheckClassPath() != null;
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    classpathDependencies = new Hashtable<>();
    Path checkPath = getCheckClassPath();
    AntClassLoader loader = null;

    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable<String, Object> classpathFileCache = new Hashtable<>();
        Object nullFileMarker = new Object();

        for (String className : dependencyMap.keySet()) {
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector<String> dependencyList = dependencyMap.get(className);
            Hashtable<File, File> dependencies = new Hashtable<>();
            classpathDependencies.put(className, dependencies);

            for (String dependency : dependencyList) {
                processClasspathDependency(loader, classpathFileCache, nullFileMarker, className, dependency, dependencies);
            }
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependency(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker,
                                         String className, String dependency, Hashtable<File, File> dependencies) throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.getOrDefault(dependency, nullFileMarker);

    if (classpathFileObject == nullFileMarker) {
        classpathFileObject = resolveClasspathDependency(loader, dependency);
        classpathFileCache.put(dependency, classpathFileObject);
    }

    if (classpathFileObject instanceof File) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object resolveClasspathDependency(AntClassLoader loader, String dependency) throws IOException {
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return null;
    }

    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return null;
    }

    if ("jar".equals(classURL.getProtocol())) {
        return resolveJarDependency(classURL);
    } else if ("file".equals(classURL.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }

    return null;
}

private File resolveJarDependency(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);

    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}