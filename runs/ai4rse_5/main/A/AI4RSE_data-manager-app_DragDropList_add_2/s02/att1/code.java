public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateIndex(index);

  if (isDuplicateAt(index, item)) {
    return;
  }

  DragDropItem<T> constructedItem = new DragDropItem<>(item);
  insertItem(index, constructedItem);
  configureDropListeners(constructedItem);
  configureDragListeners(constructedItem);
  updateDraggable();
}

private void validateIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isDuplicateAt(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insertItem(int index, DragDropItem<T> constructedItem) {
  if (index == 0) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
    return;
  }

  if (index == items.size()) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
    return;
  }

  DragDropItem<T> currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);

  items.add(index, constructedItem);
  getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void configureDropListeners(DragDropItem<T> constructedItem) {
  constructedItem.addDropBeforeListener(event ->
      handleDrop(event.getDragSourceComponent(), event.getComponent(), 0));

  constructedItem.addDropAfterListener(event ->
      handleDrop(event.getDragSourceComponent(), event.getComponent(), 1));
}

@SuppressWarnings("unchecked")
private void handleDrop(
    java.util.Optional<?> dragSourceComponent,
    Object targetComponent,
    int positionOffset) {

  Object sourceComponent = dragSourceComponent.orElse(null);

  if (!(sourceComponent instanceof DragDropList.DragDropItem<?> sourceItem)
      || !(targetComponent instanceof DragDropList.DragDropItem<?> targetItem)
      || !hasExpectedItemType(sourceItem)
      || !hasExpectedItemType(targetItem)) {
    return;
  }

  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, (DragDropItem<T>) sourceItem);
}

private boolean hasExpectedItemType(DragDropList.DragDropItem<?> dragDropItem) {
  return itemClazz.equals(dragDropItem.getItem().getClass());
}

private void configureDragListeners(DragDropItem<T> constructedItem) {
  constructedItem.addDragStartListener(event -> handleDragStart(event.getComponent()));
  constructedItem.addDragEndListener(event -> handleDragEnd(event.getComponent()));
}

private void handleDragStart(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(true));

  int draggedIndex = items.indexOf(draggedItem);
  disableAdjacentDropTargets(draggedIndex);

  draggedItem.setDropActive(false);
  draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void disableAdjacentDropTargets(int draggedIndex) {
  if (draggedIndex > 0) {
    items.get(draggedIndex - 1).setDropAfterEnabled(false);
  }

  if (draggedIndex < items.size() - 1) {
    items.get(draggedIndex + 1).setDropBeforeEnabled(false);
  }
}

private void handleDragEnd(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(false));
  draggedItem.setClassName(INVISIBLE_CSS, false);
  updateDropTargets();
}