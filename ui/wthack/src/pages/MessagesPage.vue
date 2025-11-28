<template>
  <q-page class="q-pa-md">
    <div class="row items-center justify-between q-mb-md">
      <div class="text-h5">Messages</div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="text-center q-pa-xl">
      <q-spinner color="primary" size="50px" />
      <div class="q-mt-md text-grey-7">Loading conversations...</div>
    </div>

    <!-- No Conversations -->
    <q-banner v-else-if="conversations.length === 0" class="bg-grey-2" rounded>
      <template v-slot:avatar>
        <q-icon name="chat_bubble_outline" />
      </template>
      No conversations yet. Send connection requests to start chatting!
    </q-banner>

    <!-- Conversations List -->
    <div v-else class="conversations-list">
      <q-card
        v-for="conv in conversations"
        :key="conv.sharingGroup.id"
        class="conversation-card q-mb-md"
        clickable
        @click="openConversation(conv)"
      >
        <q-card-section class="row items-center">
          <q-avatar size="64px" class="q-mr-md">
            <img :src="conv.partner.photoUrl" />
          </q-avatar>
          <div class="col">
            <div class="text-h6">{{ conv.partner.name }}</div>
            <div class="text-caption text-grey-7">{{ conv.partner.district }}</div>
            <div v-if="conv.lastMessage" class="text-body2 q-mt-xs text-grey-8">
              <span v-if="conv.lastMessage.sender.id === selectedUserId" class="text-grey-6">You: </span>
              {{ conv.lastMessage.messageText }}
            </div>
            <div v-else class="text-caption text-grey-6 q-mt-xs">
              No messages yet
            </div>
          </div>
          <div class="column items-end">
            <div v-if="conv.lastMessage" class="text-caption text-grey-6">
              {{ formatMessageTime(conv.lastMessage.sentAt) }}
            </div>
            <q-badge v-if="conv.unreadCount > 0" color="primary" class="q-mt-sm">
              {{ conv.unreadCount }}
            </q-badge>
          </div>
        </q-card-section>
      </q-card>
    </div>

    <!-- Chat Dialog (same as in PartnersPage) -->
    <q-dialog v-model="chatDialog" position="right" maximized :z-index="9999">
      <q-card style="width: 100%; max-width: 500px; height: 100%; z-index: 10000;" class="column">
        <q-card-section class="row items-center q-pb-none bg-primary text-white">
          <q-avatar size="40px" class="q-mr-sm">
            <img v-if="selectedConversation" :src="selectedConversation.partner.photoUrl" />
          </q-avatar>
          <div class="col">
            <div class="text-h6" v-if="selectedConversation">{{ selectedConversation.partner.name }}</div>
            <div class="text-caption" v-if="selectedConversation">{{ selectedConversation.partner.district }}</div>
          </div>
          <q-btn icon="close" flat round dense v-close-popup />
        </q-card-section>

        <q-separator />

        <!-- Chat Messages -->
        <q-card-section class="col scroll" style="overflow-y: auto; padding: 16px;" ref="chatContainer">
          <div v-if="loadingChat" class="text-center q-pa-md">
            <q-spinner color="primary" size="40px" />
          </div>
          
          <div v-else-if="chatMessages.length === 0" class="text-center q-pa-md text-grey-7">
            <q-icon name="chat_bubble_outline" size="48px" class="q-mb-sm" />
            <div>No messages yet. Start the conversation!</div>
          </div>

          <div v-else class="chat-messages">
            <div 
              v-for="message in chatMessages" 
              :key="message.id"
              class="message-wrapper"
              :class="{ 'message-own': message.sender.id === selectedUserId, 'message-other': message.sender.id !== selectedUserId }"
            >
              <div class="message-bubble">
                <div class="message-text">{{ message.messageText }}</div>
                <div class="message-time">{{ formatMessageTime(message.sentAt) }}</div>
              </div>
            </div>
          </div>
        </q-card-section>

        <q-separator />

        <!-- Message Input -->
        <q-card-section class="q-pa-md">
          <div class="row q-gutter-sm">
            <q-input
              v-model="newMessage"
              outlined
              dense
              placeholder="Type a message..."
              class="col"
              @keyup.enter="sendMessage"
              :disable="sendingMessage"
            >
              <template v-slot:append>
                <q-btn 
                  round 
                  dense 
                  flat 
                  icon="send" 
                  color="primary"
                  @click="sendMessage"
                  :loading="sendingMessage"
                  :disable="!newMessage.trim() || sendingMessage"
                />
              </template>
            </q-input>
          </div>
        </q-card-section>
      </q-card>
    </q-dialog>

    <!-- User Selection at Bottom -->
    <q-page-sticky position="bottom" :offset="[18, 18]">
      <q-card class="profile-selector-card">
        <q-card-section class="q-pa-md">
          <div class="text-subtitle2 q-mb-sm">Switch User Profile</div>
          <div class="text-caption text-grey-7 q-mb-md">View different user profiles for testing</div>
          <div class="profile-buttons">
            <q-btn
              v-for="user in userOptions"
              :key="user.value"
              :label="user.label.split(' (')[0]"
              :outline="selectedUserId !== user.value"
              :unelevated="selectedUserId === user.value"
              :color="selectedUserId === user.value ? 'primary' : 'grey-7'"
              @click="selectProfile(user.value)"
              class="profile-btn"
              size="md"
            />
          </div>
        </q-card-section>
      </q-card>
    </q-page-sticky>
  </q-page>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from 'boot/axios'
import { useQuasar } from 'quasar'

const $q = useQuasar()

const loading = ref(false)
const conversations = ref([])
const selectedUserId = ref(null)
const userOptions = ref([])
const chatDialog = ref(false)
const selectedConversation = ref(null)
const chatMessages = ref([])
const newMessage = ref('')
const loadingChat = ref(false)
const sendingMessage = ref(false)
const chatContainer = ref(null)

async function loadUsers() {
  try {
    const res = await api.get('/profiles')
    userOptions.value = res.data.map(u => ({
      label: `${u.name} (${u.district})`,
      value: u.id,
      name: u.name
    }))
    
    // Auto-select Charel by default, or from localStorage, or first user
    if (userOptions.value.length > 0) {
      const savedUserId = localStorage.getItem('wthack_current_user_id')
      if (savedUserId) {
        selectedUserId.value = parseInt(savedUserId)
      } else {
        // Find Charel by name
        const charelUser = userOptions.value.find(u => u.name === 'Charel')
        if (charelUser) {
          selectedUserId.value = charelUser.value
          localStorage.setItem('wthack_current_user_id', charelUser.value.toString())
        } else {
          selectedUserId.value = userOptions.value[0].value
        }
      }
    }
  } catch (err) {
    console.error('Failed to load users', err)
  }
}

async function loadConversations() {
  if (!selectedUserId.value) return

  loading.value = true
  try {
    // Get all pending requests (PROPOSED groups with chat)
    const res = await api.get(`/users/${selectedUserId.value}/pending-requests`)
    const allRequests = res.data.pendingRequests || []
    
    // Load last message for each conversation
    const conversationsWithMessages = await Promise.all(
      allRequests.map(async (request) => {
        try {
          const chatRes = await api.get(`/sharing-groups/${request.id}/chat`, {
            params: { requesterId: selectedUserId.value }
          })
          const messages = chatRes.data.messages || []
          const lastMessage = messages.length > 0 ? messages[messages.length - 1] : null
          
          // Determine partner
          const partner = request.user1.id === selectedUserId.value ? request.user2 : request.user1
          
          return {
            sharingGroup: request,
            partner: partner,
            lastMessage: lastMessage,
            unreadCount: 0 // TODO: Implement unread count
          }
        } catch (err) {
          console.error('Failed to load messages for group', request.id, err)
          const partner = request.user1.id === selectedUserId.value ? request.user2 : request.user1
          return {
            sharingGroup: request,
            partner: partner,
            lastMessage: null,
            unreadCount: 0
          }
        }
      })
    )
    
    // Sort by last message time (most recent first)
    conversations.value = conversationsWithMessages.sort((a, b) => {
      if (!a.lastMessage) return 1
      if (!b.lastMessage) return -1
      return new Date(b.lastMessage.sentAt) - new Date(a.lastMessage.sentAt)
    })
  } catch (err) {
    console.error('Failed to load conversations', err)
    conversations.value = []
  } finally {
    loading.value = false
  }
}

async function openConversation(conv) {
  selectedConversation.value = conv
  chatDialog.value = true
  await loadChatMessages()
}

async function loadChatMessages() {
  if (!selectedConversation.value) return

  loadingChat.value = true
  try {
    const res = await api.get(`/sharing-groups/${selectedConversation.value.sharingGroup.id}/chat`, {
      params: { requesterId: selectedUserId.value }
    })
    chatMessages.value = res.data.messages || []
    
    setTimeout(() => {
      scrollChatToBottom()
    }, 100)
  } catch (err) {
    console.error('Failed to load chat messages', err)
    $q.notify({
      type: 'negative',
      message: 'Failed to load chat messages',
      caption: err.response?.data?.message || 'Please try again'
    })
  } finally {
    loadingChat.value = false
  }
}

async function sendMessage() {
  if (!newMessage.value.trim() || !selectedConversation.value) return

  sendingMessage.value = true
  try {
    await api.post(`/sharing-groups/${selectedConversation.value.sharingGroup.id}/chat`, {
      senderId: selectedUserId.value,
      messageText: newMessage.value.trim()
    })

    newMessage.value = ''
    await loadChatMessages()
    await loadConversations() // Refresh to update last message

    $q.notify({
      type: 'positive',
      message: 'Message sent',
      timeout: 1000
    })
  } catch (err) {
    console.error('Failed to send message', err)
    $q.notify({
      type: 'negative',
      message: 'Failed to send message',
      caption: err.response?.data?.message || 'Please try again'
    })
  } finally {
    sendingMessage.value = false
  }
}

function scrollChatToBottom() {
  if (chatContainer.value) {
    const container = chatContainer.value.$el || chatContainer.value
    container.scrollTop = container.scrollHeight
  }
}

function formatMessageTime(dateString) {
  if (!dateString) return ''
  const date = new Date(dateString)
  const now = new Date()
  const diffMs = now - date
  const diffMins = Math.floor(diffMs / 60000)
  
  if (diffMins < 1) return 'Just now'
  if (diffMins < 60) return `${diffMins}m ago`
  
  const diffHours = Math.floor(diffMins / 60)
  if (diffHours < 24) return `${diffHours}h ago`
  
  return date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

async function selectProfile(userId) {
  if (selectedUserId.value === userId) return
  
  selectedUserId.value = userId
  localStorage.setItem('wthack_current_user_id', userId.toString())
  await loadConversations()
}

onMounted(async () => {
  await loadUsers()
  if (selectedUserId.value) {
    await loadConversations()
  }
})
</script>

<style scoped>
.conversations-list {
  margin-top: 16px;
}

.conversation-card {
  border-radius: 12px;
  transition: box-shadow 0.2s, transform 0.2s;
  cursor: pointer;
}

.conversation-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

/* Chat Styles */
.chat-messages {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.message-wrapper {
  display: flex;
  width: 100%;
}

.message-wrapper.message-own {
  justify-content: flex-end;
}

.message-wrapper.message-other {
  justify-content: flex-start;
}

.message-bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 16px;
  word-wrap: break-word;
}

.message-own .message-bubble {
  background: #e0e0e0;
  color: #333;
  border-bottom-right-radius: 4px;
}

.message-other .message-bubble {
  background: #1976d2;
  color: white;
  border-bottom-left-radius: 4px;
}

.message-text {
  font-size: 0.95rem;
  line-height: 1.4;
  margin-bottom: 4px;
}

.message-time {
  font-size: 0.7rem;
  opacity: 0.7;
  text-align: right;
}

.message-other .message-time {
  text-align: left;
}

.profile-selector-card {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  border-radius: 12px;
  max-width: 600px;
}

.profile-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.profile-btn {
  text-transform: uppercase;
  font-weight: 500;
  min-width: 100px;
}

@media (max-width: 640px) {
  .profile-selector-card {
    width: calc(100vw - 36px);
    max-width: none;
  }
  
  .profile-btn {
    min-width: 80px;
    font-size: 0.875rem;
  }
  
  .message-bubble {
    max-width: 85%;
  }
}
</style>
