private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    Hashtable dependencyMap = loadDependencyMap(cacheFile);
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

private Hashtable loadDependencyMap(File cacheFile) throws IOException {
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

        Vector dependencies =
            getCachedDependencies(info, dependencyMap, cacheFile);

        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencies);
            cacheDirty = true;
        }

        addAffectedClasses(info, dependencies);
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
    if (cacheFile == null
        || !cacheFile.exists()
        || cacheFile.lastModified() <= info.absoluteFile.lastModified()) {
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
    Enumeration dependencyEnumeration = analyzer.getClassDependencies();

    while (dependencyEnumeration.hasMoreElements()) {
        Object dependency = dependencyEnumeration.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void addAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependentClass =
            (String) dependencyEnumeration.nextElement();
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
        buildClasspathDependencies(dependencyMap, loader);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void buildClasspathDependencies(Hashtable dependencyMap,
                                        AntClassLoader loader)
    throws IOException {
    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        Vector dependencies = (Vector) dependencyMap.get(className);

        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Hashtable classFiles = new Hashtable();
        classpathDependencies.put(className, classFiles);

        addClasspathDependencies(className, dependencies, classFiles,
                                 classpathFileCache, nullFileMarker, loader);
    }
}

private void addClasspathDependencies(String className,
                                      Vector dependencies,
                                      Hashtable classFiles,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker,
                                      AntClassLoader loader)
    throws IOException {
    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency =
            (String) dependencyEnumeration.nextElement();
        Object classpathFile = classpathFileCache.get(dependency);

        log("Looking for " + dependency, Project.MSG_DEBUG);

        if (classpathFile == null) {
            classpathFile = findClasspathFile(
                className, dependency, nullFileMarker, loader);
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            classFiles.put(file, file);
        }
    }
}

private Object findClasspathFile(String className,
                                 String dependency,
                                 Object nullFileMarker,
                                 AntClassLoader loader)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classUrl =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classUrl, Project.MSG_DEBUG);

    if (classUrl == null) {
        return nullFileMarker;
    }

    File classpathFile = toClasspathFile(classUrl);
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

private File toClasspathFile(URL classUrl) throws IOException {
    String protocol = classUrl.getProtocol();

    if ("jar".equals(protocol)) {
        return getJarFile(classUrl);
    }

    if ("file".equals(protocol)) {
        return new File(FileUtils.getFileUtils()
            .fromURI(classUrl.toExternalForm()));
    }

    return null;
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