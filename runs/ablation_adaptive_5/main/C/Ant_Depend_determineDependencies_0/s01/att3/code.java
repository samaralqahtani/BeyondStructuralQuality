private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    Hashtable dependencyMap = new Hashtable();
    File cacheFile = null;
    boolean cacheFileExists = false;
    long cacheLastModified = Long.MAX_VALUE;

    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }

    boolean cacheDirty = buildDependencyMaps(
        dependencyMap, cacheFileExists, cacheLastModified);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private boolean buildDependencyMaps(Hashtable dependencyMap,
                                    boolean cacheFileExists,
                                    long cacheLastModified)
    throws IOException {

    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencies = getCachedDependencies(
            info, dependencyMap, cacheFileExists, cacheLastModified);

        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencies);
            cacheDirty = true;
        }

        addAffectedClasses(info, dependencies);
    }

    return cacheDirty;
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     Hashtable dependencyMap,
                                     boolean cacheFileExists,
                                     long cacheLastModified) {
    if (cache == null
        || !cacheFileExists
        || cacheLastModified <= info.absoluteFile.lastModified()) {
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
    Enumeration dependencyNames = analyzer.getClassDependencies();

    while (dependencyNames.hasMoreElements()) {
        Object dependency = dependencyNames.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void addAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyNames = dependencies.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependency = (String) dependencyNames.nextElement();
        Hashtable affectedClasses =
            (Hashtable) affectedClassMap.get(dependency);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependency, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependency + " affects " + info.className, Project.MSG_DEBUG);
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
        buildClasspathDependencyMap(loader, dependencyMap);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void buildClasspathDependencyMap(AntClassLoader loader,
                                         Hashtable dependencyMap)
    throws IOException {

    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);

        addClasspathDependencies(loader, className, dependencyList,
                                 dependencies, classpathFileCache,
                                 nullFileMarker);
    }
}

private void addClasspathDependencies(AntClassLoader loader,
                                      String className,
                                      Vector dependencyList,
                                      Hashtable dependencies,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker)
    throws IOException {

    Enumeration dependencyNames = dependencyList.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependency = (String) dependencyNames.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);

        Object classpathFile = classpathFileCache.get(dependency);
        if (classpathFile == null) {
            classpathFile = findClasspathFile(
                loader, className, dependency, nullFileMarker);
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            dependencies.put(file, file);
        }
    }
}

private Object findClasspathFile(AntClassLoader loader,
                                 String className,
                                 String dependency,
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

    Object classpathFile = getClasspathFile(classURL, nullFileMarker);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private Object getClasspathFile(URL classURL, Object nullFileMarker)
    throws IOException {

    if ("jar".equals(classURL.getProtocol())) {
        return getJarFile(classURL);
    }

    if ("file".equals(classURL.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(
            classURL.toExternalForm()));
    }

    return nullFileMarker;
}

private File getJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);

    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}