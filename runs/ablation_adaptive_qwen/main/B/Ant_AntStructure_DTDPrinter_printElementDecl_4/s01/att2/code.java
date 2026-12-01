public void printElementDecl(PrintWriter out, Project p,
                             String name, Class element)
{
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    printElementContent(out, name, element, ih);
    printElementAttributes(out, name, ih);
    printNestedElements(out, p, ih);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private void printElementContent(PrintWriter out, String name, Class element, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" ");

    if (org.apache.tools.ant.types.Reference.class.equals(element)) {
        printReferenceElement(out, sb, name);
        return;
    }

    Vector contentElements = getContentElements(ih);
    
    if (contentElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        appendContentElements(sb, contentElements);
    }
    sb.append(">");
    out.println(sb);
}

private void printReferenceElement(PrintWriter out, StringBuffer sb, String name) {
    sb.append("EMPTY>").append(LINE_SEP);
    sb.append("<!ATTLIST ").append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");
    sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private Vector getContentElements(IntrospectionHelper ih) {
    Vector v = new Vector();
    if (ih.supportsCharacters()) {
        v.addElement("#PCDATA");
    }

    if (TaskContainer.class.isAssignableFrom(ih.getElementClass())) {
        v.addElement(TASKS);
    }

    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        v.addElement(e.nextElement());
    }
    return v;
}

private void appendContentElements(StringBuffer sb, Vector elements) {
    sb.append("(");
    final int count = elements.size();
    for (int i = 0; i < count; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(elements.elementAt(i));
    }
    sb.append(")");
    if (count > 1 || !elements.elementAt(0).equals("#PCDATA")) {
        sb.append("*");
    }
}

private void printElementAttributes(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ATTLIST ");
    sb.append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }

        sb.append(LINE_SEP).append("          ")
            .append(attrName).append(" ");
        
        Class type = ih.getAttributeType(attrName);
        appendAttributeType(sb, type);
        sb.append("#IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private void appendAttributeType(StringBuffer sb, Class type) {
    if (type.equals(java.lang.Boolean.class)
        || type.equals(java.lang.Boolean.TYPE)) {
        sb.append(BOOLEAN).append(" ");
    } else if (Reference.class.isAssignableFrom(type)) {
        sb.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttributeType(sb, type);
    } else if (isEnumClass(type)) {
        appendEnumValueType(sb, type);
    } else {
        sb.append("CDATA ");
    }
}

private boolean isEnumClass(Class type) {
    return type.getSuperclass() != null 
        && type.getSuperclass().getName().equals("java.lang.Enum");
}

private void appendEnumeratedAttributeType(StringBuffer sb, Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null
            || values.length == 0
            || !areNmtokens(values)) {
            sb.append("CDATA ");
        } else {
            sb.append("(");
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(values[i]);
            }
            sb.append(") ");
        }
    } catch (InstantiationException ie) {
        sb.append("CDATA ");
    } catch (IllegalAccessException ie) {
        sb.append("CDATA ");
    }
}

private void appendEnumValueType(StringBuffer sb, Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null)
            .invoke(null, (Object[]) null);
        if (values.length == 0) {
            sb.append("CDATA ");
        } else {
            sb.append('(');
            for (int i = 0; i < values.length; i++) {
                if (i != 0) {
                    sb.append(" | ");
                }
                sb.append(type.getMethod("name", (Class[]) null)
                          .invoke(values[i], (Object[]) null));
            }
            sb.append(") ");
        }
    } catch (Exception x) {
        sb.append("CDATA ");
    }
}

private void printNestedElements(PrintWriter out, Project p, IntrospectionHelper ih) {
    // Process nested elements recursively
    // Note: This assumes TASKS and TYPES are defined as constants in the class
    Vector contentElements = getContentElements(ih);
    final int count = contentElements.size();
    for (int i = 0; i < count; i++) {
        String nestedName = (String) contentElements.elementAt(i);
        if (!"#PCDATA".equals(nestedName)
            && !TASKS.equals(nestedName)
            && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}