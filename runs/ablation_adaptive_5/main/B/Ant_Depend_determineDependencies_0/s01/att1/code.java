private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    Hashtable dependencyMap = loadDependencyCache(cacheFile);
    boolean cacheDirty = collectDependencies(dependencyMap, cacheFile);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private File getDependencyCacheFile() {
    if (cache == null) {
        return null;
    }
    return new File(cache, CACHE_FILE_NAME);
}

private Hashtable loadDependencyCache(File cacheFile) throws IOException {
    if (cacheFile != null && cacheFile.exists()) {
        return readCachedDependencies(cacheFile);
    }
    return new Hashtable();
}

private boolean collectDependencies(Hashtable dependencyMap, File cacheFile)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        addClassFileInfo(info);

        Vector dependencies = getCachedDependencies(
            info, dependencyMap, cacheFile);

        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencies);
            cacheDirty = true;
        }

        registerAffectedClasses(info, dependencies);
    }

    return cacheDirty;
}

private void addClassFileInfo(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     Hashtable dependencyMap,
                                     File cacheFile) {
    if (cacheFile == null || !cacheFile.exists()) {
        return null;
    }

    if (cacheFile.lastModified() <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) dependencyMap.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencies = new Vector();
    Enumeration dependencyEnum = analyzer.getClassDependencies();
    while (dependencyEnum.hasMoreElements()) {
        Object dependency = dependencyEnum.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }
    return dependencies;
}

private void registerAffectedClasses(ClassFileInfo info,
                                     Vector dependencies) {
    Enumeration dependencyEnum = dependencies.elements();
    while (dependencyEnum.hasMoreElements()) {
        String dependentClass = (String) dependencyEnum.nextElement();
        Hashtable affectedClasses =
            (Hashtable) affectedClassMap.get(dependentClass);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className,
            Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable dependencyMap)
    throws IOException {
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
        collectClasspathDependencies(dependencyMap, loader);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void collectClasspathDependencies(Hashtable dependencyMap,
                                          AntClassLoader loader)
    throws IOException {
    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classes = dependencyMap.keys();

    while (classes.hasMoreElements()) {
        String className = (String) classes.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);

        Vector dependencyList = (Vector) dependencyMap.get(className);
        collectClassDependencies(className, dependencyList, dependencies,
                                 loader, classpathFileCache, nullFileMarker);
    }
}

private void collectClassDependencies(String className,
                                      Vector dependencyList,
                                      Hashtable dependencies,
                                      AntClassLoader loader,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker)
    throws IOException {
    Enumeration dependencyEnum = dependencyList.elements();

    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
        Object classpathFile = getClasspathFile(
            className, dependency, loader, classpathFileCache, nullFileMarker);

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            dependencies.put(file, file);
        }
    }
}

private Object getClasspathFile(String className,
                                String dependency,
                                AntClassLoader loader,
                                Hashtable classpathFileCache,
                                Object nullFileMarker)
    throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);

    Object classpathFile = classpathFileCache.get(dependency);
    if (classpathFile != null) {
        return classpathFile;
    }

    classpathFile = resolveClasspathFile(
        className, dependency, loader, nullFileMarker);
    classpathFileCache.put(dependency, classpathFile);
    return classpathFile;
}

private Object resolveClasspathFile(String className,
                                    String dependency,
                                    AntClassLoader loader,
                                    Object nullFileMarker)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classURL =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return nullFileMarker;
    }

    File classpathFile = toClasspathFile(classURL);
    if (classpathFile == null) {
        return nullFileMarker;
    }

    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private File toClasspathFile(URL classURL) throws IOException {
    if ("jar".equals(classURL.getProtocol())) {
        return getJarFile(classURL);
    }

    if ("file".equals(classURL.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(
            classURL.toExternalForm()));
    }

    return null;
}

private File getJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');

    if (classMarker < 0) {
        throw new IOException("Invalid jar URL: " + classURL);
    }

    jarFilePath = jarFilePath.substring(0, classMarker);
    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}