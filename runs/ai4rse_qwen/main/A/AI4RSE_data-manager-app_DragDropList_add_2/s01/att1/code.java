public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = createAndConfigureItem(item);
    insertItemAtPosition(index, constructedItem);
    updateDraggable();
    setupDropListeners(constructedItem);
    setupDragListeners(constructedItem);
}

private void validateIndex(int index) {
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
}

private boolean shouldSkipAddition(int index, T item) {
    return !(index == 0 || index == items.size()) && getAt(index) == item;
}

private DragDropItem<T> createAndConfigureItem(T item) {
    return new DragDropItem<>(item);
}

private void insertItemAtPosition(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        addItemAsFirst(constructedItem);
    } else if (index == items.size()) {
        addItemAsLast(constructedItem);
    } else {
        addItemAtIndex(index, constructedItem);
    }
}

private void addItemAsFirst(DragDropItem<T> item) {
    items.addFirst(item);
    getContent().addComponentAsFirst(item);
}

private void addItemAsLast(DragDropItem<T> item) {
    items.add(item);
    getContent().add(item);
    item.setDropAfterEnabled(true);
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    setupDropBeforeListener(constructedItem);
    setupDropAfterListener(constructedItem);
}

private void setupDropBeforeListener(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> {
        if (isValidDropEvent(dropEvent)) {
            handleDropBefore(dropEvent, constructedItem);
        }
    });
}

private void setupDropAfterListener(DragDropItem<T> constructedItem) {
    constructedItem.addDropAfterListener(dropEvent -> {
        if (isValidDropEvent(dropEvent)) {
            handleDropAfter(dropEvent, constructedItem);
        }
    });
}

private boolean isValidDropEvent(DropEvent dropEvent) {
    return dropEvent.getDragSourceComponent().isPresent() &&
           dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?> sourceDragDropItem &&
           dropEvent.getComponent() instanceof DragDropItem<?> targetDragDropItem &&
           itemClazz.equals(targetDragDropItem.getItem().getClass()) &&
           itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void handleDropBefore(DropEvent dropEvent, DragDropItem<T> constructedItem) {
    DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
    int dropPosition = items.indexOf(targetDragDropItem);
    @SuppressWarnings("unchecked")
    DragDropItem<T> sourceDragDropItem = (DragDropItem<T>) dropEvent.getDragSourceComponent().orElseThrow();
    move(dropPosition, sourceDragDropItem);
}

private void handleDropAfter(DropEvent dropEvent, DragDropItem<T> constructedItem) {
    DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
    int dropPosition = items.indexOf(targetDragDropItem);
    @SuppressWarnings("unchecked")
    DragDropItem<T> sourceDragDropItem = (DragDropItem<T>) dropEvent.getDragSourceComponent().orElseThrow();
    move(dropPosition + 1, sourceDragDropItem);
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    setupDragStartListener(constructedItem);
    setupDragEndListener(constructedItem);
}

private void setupDragStartListener(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(dragStartEvent -> {
        activateAllDropTargets();
        int draggedIdx = items.indexOf(dragStartEvent.getComponent());
        disableAdjacentDropTargets(draggedIdx);
        dragStartEvent.getComponent().setDropActive(false);
        dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
    });
}

private void activateAllDropTargets() {
    items.forEach(it -> it.setDropActive(true));
}

private void disableAdjacentDropTargets(int draggedIdx) {
    if (draggedIdx > 0) {
        DragDropItem<T> previous = items.get(draggedIdx - 1);
        previous.setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        DragDropItem<T> nextItem = items.get(draggedIdx + 1);
        nextItem.setDropBeforeEnabled(false);
    }
}

private void setupDragEndListener(DragDropItem<T> constructedItem) {
    constructedItem.addDragEndListener(dragEndEvent -> {
        deactivateAllDropTargets();
        dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
        updateDropTargets();
    });
}

private void deactivateAllDropTargets() {
    items.forEach(it -> it.setDropActive(false));
}