private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    Hashtable dependencyMap = new Hashtable();
    File cacheFile = cache == null ? null : new File(cache, CACHE_FILE_NAME);
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    long cacheLastModified = cacheFileExists
        ? cacheFile.lastModified() : Long.MAX_VALUE;

    if (cacheFileExists) {
        dependencyMap = readCachedDependencies(cacheFile);
    }

    boolean cacheDirty = processClassFiles(
        dependencyMap, cacheFileExists, cacheLastModified);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private boolean processClassFiles(Hashtable dependencyMap,
                                  boolean cacheFileExists,
                                  long cacheLastModified)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        classFileInfoMap.put(info.className, info);
        log("Adding class info for " + info.className, Project.MSG_DEBUG);

        Vector dependencyList = getCachedDependencies(
            info, dependencyMap, cacheFileExists, cacheLastModified);

        if (dependencyList == null) {
            dependencyList = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencyList);
            cacheDirty = true;
        }

        registerAffectedClasses(info, dependencyList);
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

private void registerAffectedClasses(ClassFileInfo info,
                                     Vector dependencyList) {
    Enumeration dependencies = dependencyList.elements();

    while (dependencies.hasMoreElements()) {
        String dependentClass = (String) dependencies.nextElement();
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
        populateClasspathDependencies(dependencyMap, loader);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void populateClasspathDependencies(Hashtable dependencyMap,
                                           AntClassLoader loader)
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

        addClasspathDependencies(
            className,
            dependencyList,
            dependencies,
            classpathFileCache,
            nullFileMarker,
            loader);
    }
}

private void addClasspathDependencies(String className,
                                      Vector dependencyList,
                                      Hashtable dependencies,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker,
                                      AntClassLoader loader)
    throws IOException {
    Enumeration dependencyNames = dependencyList.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependency = (String) dependencyNames.nextElement();
        Object classpathFile = getClasspathFile(
            className,
            dependency,
            classpathFileCache,
            nullFileMarker,
            loader);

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
                                Hashtable classpathFileCache,
                                Object nullFileMarker,
                                AntClassLoader loader)
    throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);

    Object cachedFile = classpathFileCache.get(dependency);
    if (cachedFile != null) {
        return cachedFile;
    }

    Object classpathFile = nullFileMarker;
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
    } else {
        URL classUrl =
            loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classUrl, Project.MSG_DEBUG);

        if (classUrl != null) {
            classpathFile = toClasspathFile(classUrl, nullFileMarker);
            log("Class " + className + " depends on " + classpathFile
                + " due to " + dependency, Project.MSG_DEBUG);
        }
    }

    classpathFileCache.put(dependency, classpathFile);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private Object toClasspathFile(URL classUrl, Object nullFileMarker)
    throws IOException {
    String protocol = classUrl.getProtocol();

    if ("jar".equals(protocol)) {
        return getJarFile(classUrl);
    }

    if ("file".equals(protocol)) {
        return new File(
            FileUtils.getFileUtils().fromURI(classUrl.toExternalForm()));
    }

    return nullFileMarker;
}

private File getJarFile(URL classUrl) throws IOException {
    String jarFilePath = classUrl.getFile();
    int classMarker = jarFilePath.indexOf('!');

    if (classMarker < 0) {
        throw new IOException("Invalid jar URL: " + classUrl);
    }

    jarFilePath = jarFilePath.substring(0, classMarker);
    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}