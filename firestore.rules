rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/memories/{memoryId} {
      allow read, delete: if request.auth != null && request.auth.uid == userId;
      allow create, update: if request.auth != null
        && request.auth.uid == userId
        && request.resource.data.keys().hasOnly([
          'id', 'title', 'content', 'category', 'createdAt', 'updatedAt', 'deletedAt'
        ])
        && request.resource.data.id == memoryId
        && request.resource.data.title is string
        && request.resource.data.title.size() <= 120
        && request.resource.data.content is string
        && request.resource.data.content.size() <= 10000
        && request.resource.data.category is string
        && request.resource.data.category.size() <= 60;
    }
  }
}
