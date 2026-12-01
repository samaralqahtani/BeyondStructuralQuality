private void determineDependencies() throws IOException {
    initializeDependencyMaps();

    File cacheFile = setupCacheFile();
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    long cacheLastModified = cacheFileExists ? cacheFile.lastModified() : Long.MAX_VALUE;

    Hashtable<String, Vector<String>> dependencyMap = cacheFileExists ? readCachedDependencies(cacheFile) : new Hashtable<>();
    processClassFiles(dependencyMap, cacheFileExists, cacheLastModified);

    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        determineClasspathDependencies(dependencyMap, checkPath);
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
    return new File(cache, CACHE_FILE_NAME);
}

private void processClassFiles(Hashtable<String, Vector<String>> dependencyMap, boolean cacheFileExists, long cacheLastModified) throws IOException {
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(info, dependencyMap, cacheFileExists, cacheLastModified);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector<String> getDependencyList(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap, boolean cacheFileExists, long cacheLastModified) throws IOException {
    Vector<String> dependencyList = null;

    if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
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
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String dependency = depEnum.nextElement();
        dependencyList.add(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClassMap(ClassFileInfo info, Vector<String> dependencyList) {
    for (String dependentClass : dependencyList) {
        Hashtable<String, ClassFileInfo> affectedClasses = (Hashtable<String, ClassFileInfo>) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, Path checkPath) throws IOException {
    classpathDependencies = new Hashtable<>();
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

private void processClasspathDependency(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, String dependency, Hashtable<File, File> dependencies) throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.get(dependency);

    if (classpathFileObject == null) {
        classpathFileObject = resolveClasspathDependency(loader, dependency, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }

    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object resolveClasspathDependency(AntClassLoader loader, String dependency, Object nullFileMarker) throws IOException {
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return nullFileMarker;
    }

    if (classURL.getProtocol().equals("jar")) {
        return resolveJarDependency(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }

    return nullFileMarker;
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