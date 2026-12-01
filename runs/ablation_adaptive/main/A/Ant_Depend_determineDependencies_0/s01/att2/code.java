private void determineDependencies() throws IOException {
    initializeDependencyMaps();

    Hashtable<String, Vector<String>> dependencyMap = readDependencyCache();

    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(info, dependencyMap);

        updateAffectedClasses(info, dependencyList);
    }

    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        determineClasspathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }

    // write the dependency cache to the disk
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    cacheDirty = false;
}

private Hashtable<String, Vector<String>> readDependencyCache() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    File cacheFile = null;
    boolean cacheFileExists = true;
    long cacheLastModified = Long.MAX_VALUE;

    // read the dependency cache from the disk
    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) {
    Vector<String> dependencyList = null;

    if (cache != null) {
        // try to read the dependency info from the map if it is
        // not out of date
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            // depFile exists and is newer than the class file
            // need to get dependency list from the map.
            dependencyList = dependencyMap.get(info.className);
        }
    }

    if (dependencyList == null) {
        // not cached - so need to read directly from the class file
        dependencyList = readDependenciesFromClassFile(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }
    return dependencyList;
}

private Vector<String> readDependenciesFromClassFile(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector<String> dependencyList) {
    // This class depends on each class in the dependency list. For each
    // one of those, add this class into their affected classes list
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();

        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, Path checkPath) throws IOException {
    // now determine which jars each class depends upon
    classpathDependencies = new Hashtable<>();
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);

        Hashtable<String, Object> classpathFileCache = new Hashtable<>();
        Object nullFileMarker = new Object();
        for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = e.nextElement();
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector<String> dependencyList = dependencyMap.get(className);
            Hashtable<File, File> dependencies = new Hashtable<>();
            classpathDependencies.put(className, dependencies);
            processClasspathDependencies(loader, classpathFileCache, nullFileMarker, className, dependencyList, dependencies);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependencies(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, Vector<String> dependencyList, Hashtable<File, File> dependencies) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = getClasspathFileObject(loader, nullFileMarker, dependency);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        if (classpathFileObject != nullFileMarker) {
            // we need to add this jar to the list for this class.
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(AntClassLoader loader, Object nullFileMarker, String dependency) throws IOException {
    Object classpathFileObject = nullFileMarker;

    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileFromURL(classURL);
            log("Class " + className + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileFromURL(URL classURL) throws IOException {
    Object classpathFileObject;
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            classpathFileObject = new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return classpathFileObject;
}