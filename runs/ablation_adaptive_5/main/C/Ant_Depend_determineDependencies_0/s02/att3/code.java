private static final class DependencyCache {
    private Hashtable dependencies = new Hashtable();
    private boolean fileExists = true;
    private long lastModified = Long.MAX_VALUE;
    private boolean dirty;
}

private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    DependencyCache dependencyCache = loadDependencyCache();
    indexClassFiles(dependencyCache);

    Path checkPath = getCheckClassPath();
    if (checkPath == null) {
        classpathDependencies = null;
        log("No classpath to check", Project.MSG_DEBUG);
    } else {
        determineClasspathDependencies(
            dependencyCache.dependencies, checkPath);
    }

    if (cache != null && dependencyCache.dirty) {
        writeCachedDependencies(dependencyCache.dependencies);
    }
}

private DependencyCache loadDependencyCache() throws IOException {
    DependencyCache dependencyCache = new DependencyCache();

    if (cache == null) {
        return dependencyCache;
    }

    File cacheFile = new File(cache, CACHE_FILE_NAME);
    dependencyCache.fileExists = cacheFile.exists();
    dependencyCache.lastModified = cacheFile.lastModified();

    if (dependencyCache.fileExists) {
        dependencyCache.dependencies = readCachedDependencies(cacheFile);
    }

    return dependencyCache;
}

private void indexClassFiles(DependencyCache dependencyCache)
    throws IOException {
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencies = getDependencies(info, dependencyCache);
        addAffectedClasses(info, dependencies);
    }
}

private Vector getDependencies(ClassFileInfo info,
                               DependencyCache dependencyCache)
    throws IOException {
    Vector dependencies = getCachedDependencies(info, dependencyCache);

    if (dependencies == null) {
        dependencies = analyzeDependencies(info);
        dependencyCache.dependencies.put(info.className, dependencies);
        dependencyCache.dirty = true;
    }

    return dependencies;
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     DependencyCache dependencyCache) {
    if (cache == null
        || !dependencyCache.fileExists
        || dependencyCache.lastModified <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) dependencyCache.dependencies.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) throws IOException {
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

private void addAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyEnum = dependencies.elements();

    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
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

private void determineClasspathDependencies(Hashtable dependencyMap,
                                            Path checkPath)
    throws IOException {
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
    Enumeration classes = dependencyMap.keys();

    while (classes.hasMoreElements()) {
        String className = (String) classes.nextElement();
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
    Enumeration dependencyEnum = dependencies.elements();

    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
        Object classpathFile = getClasspathFile(
            className, dependency, classpathFileCache, nullFileMarker, loader);

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            classFiles.put(file, file);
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

    Object classpathFile = classpathFileCache.get(dependency);
    if (classpathFile != null) {
        return classpathFile;
    }

    classpathFile = findClasspathFile(
        className, dependency, nullFileMarker, loader);
    classpathFileCache.put(dependency, classpathFile);
    return classpathFile;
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

    URL classURL =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return nullFileMarker;
    }

    File classpathFile = toClasspathFile(classURL, nullFileMarker);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private Object toClasspathFile(URL classURL, Object nullFileMarker)
    throws IOException {
    if ("jar".equals(classURL.getProtocol())) {
        return getJarFile(classURL);
    }

    if ("file".equals(classURL.getProtocol())) {
        return new File(
            FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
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