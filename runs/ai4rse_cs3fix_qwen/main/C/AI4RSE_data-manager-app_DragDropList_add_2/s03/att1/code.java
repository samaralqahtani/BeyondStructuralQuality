public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateIndex(index);
  
  if (isDuplicateItemAtPosition(index, item)) {
    return;
  }

  var constructedItem = new DragDropItem<>(item);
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

private boolean isDuplicateItemAtPosition(int index, T item) {
  return !(index == 0 || index == items.size()) && getAt(index) == item;
}

private void insertItemAtPosition(int index, DragDropItem<T> constructedItem) {
  if (index == 0) {
    handleInsertFirst(constructedItem);
  } else if (index == items.size()) {
    handleInsertLast(constructedItem);
  } else {
    handleInsertMiddle(index, constructedItem);
  }
}

private void handleInsertFirst(DragDropItem<T> constructedItem) {
  items.addFirst(constructedItem);
  getContent().addComponentAsFirst(constructedItem);
}

private void handleInsertLast(DragDropItem<T> constructedItem) {
  items.add(constructedItem);
  getContent().add(constructedItem);
  constructedItem.setDropAfterEnabled(true);
}

private void handleInsertMiddle(int index, DragDropItem<T> constructedItem) {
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
    if (!isValidDropEvent(dropEvent)) return;
    
    DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
    DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
    
    if (areValidDragDropItems(sourceDragDropItem, targetDragDropItem)) {
      var dropPosition = items.indexOf(targetDragDropItem);
      move(dropPosition, (DragDropItem<T>) sourceDragDropItem);
    }
  });
}

private void setupDropAfterListener(DragDropItem<T> constructedItem) {
  constructedItem.addDropAfterListener(dropEvent -> {
    if (!isValidDropEvent(dropEvent)) return;
    
    DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
    DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
    
    if (areValidDragDropItems(sourceDragDropItem, targetDragDropItem)) {
      var dropPosition = items.indexOf(targetDragDropItem);
      move(dropPosition + 1, (DragDropItem<T>) sourceDragDropItem);
    }
  });
}

private boolean isValidDropEvent(DropEvent dropEvent) {
  return dropEvent.getDragSourceComponent().isPresent();
}

private boolean areValidDragDropItems(DragDropItem<?> source, DragDropItem<?> target) {
  return itemClazz.equals(target.getItem().getClass()) && 
         itemClazz.equals(source.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
  setupDragStartListener(constructedItem);
  setupDragEndListener(constructedItem);
}

private void setupDragStartListener(DragDropItem<T> constructedItem) {
  constructedItem.addDragStartListener(dragStartEvent -> {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    
    disableAdjacentDropTargets(draggedIdx);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
  });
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
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
  });
}