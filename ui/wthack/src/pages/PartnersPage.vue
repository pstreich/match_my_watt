<template>
  <q-page class="q-pa-md">
    <div class="row items-center justify-between q-mb-md">
      <div class="text-h5">Energy Sharing Partners</div>
    </div>

    <!-- Tabs for Requests and Find Partners -->
    <q-tabs
      v-model="activeTab"
      dense
      class="text-grey"
      active-color="primary"
      indicator-color="primary"
      align="left"
      narrow-indicator
    >
      <q-tab name="find" label="Find Partners" />
      <q-tab name="incoming" label="Incoming Requests" :badge="pendingRequests.length || undefined" />
      <q-tab name="outgoing" label="Pending Requests" :badge="outgoingRequests.length || undefined" />
      <q-tab name="matched" label="Matched Connections" :badge="matchedConnections.length || undefined" />
    </q-tabs>

    <q-separator />

    <q-tab-panels v-model="activeTab" animated>
      <!-- Find Partners Tab -->
      <q-tab-panel name="find">

        <div class="text-h6 q-mb-md">Find New Partners</div>
        
        <!-- Loading State -->
        <div v-if="loading" class="text-center q-pa-xl">
          <q-spinner color="primary" size="50px" />
          <div class="q-mt-md text-grey-7">Finding potential partners...</div>
        </div>

        <!-- Error State -->
        <q-banner v-else-if="error" class="bg-negative text-white" rounded>
          <template v-slot:avatar>
            <q-icon name="error" />
          </template>
          {{ errorMessage }}
        </q-banner>

        <!-- No Data State -->
        <q-banner v-else-if="noLoadCurveData" class="bg-warning text-white" rounded>
          <template v-slot:avatar>
            <q-icon name="warning" />
          </template>
          Please upload your load curve data first to find partners.
          <template v-slot:action>
            <q-btn flat label="Upload Data" @click="goToProfile" />
          </template>
        </q-banner>

        <!-- No Matches State -->
        <q-banner v-else-if="partners.length === 0 && !loading" class="bg-info text-white" rounded>
          <template v-slot:avatar>
            <q-icon name="info" />
          </template>
          No potential partners found in your district at this time.
        </q-banner>

        <!-- Partners List -->
        <div v-else class="partners-grid">
      <q-card
        v-for="match in partners"
        :key="match.partner.id"
        class="partner-card"
        :class="{ 'has-pending-request': match.hasPendingRequest }"
        @click="viewPartnerDetail(match)"
      >
        <q-img :src="match.partner.photoUrl" ratio="4/3" class="partner-img">
          <div class="absolute-top-right q-pa-sm">
            <q-badge color="green" class="text-bold">
              {{ formatEnergy(match.shareableEnergyKwh) }} kWh
            </q-badge>
          </div>
          <div v-if="match.hasPendingRequest" class="absolute-top-left q-pa-sm">
            <q-badge color="orange" class="text-bold">
              <q-icon name="mail" size="xs" class="q-mr-xs" />
              Sent Request
            </q-badge>
          </div>
          <!-- User Type Badge -->
          <div v-if="match.partner.userType === 'COMPANY'" class="absolute-bottom-left q-pa-sm">
            <q-badge color="blue-grey-8" class="text-bold">
              <q-icon name="business" size="xs" class="q-mr-xs" />
              Company
            </q-badge>
          </div>
        </q-img>

        <q-card-section>
          <div class="text-h6">
            {{ match.partner.name }}
            <q-badge v-if="match.partner.userType === 'COMPANY'" color="blue-grey-8" class="q-ml-xs">
              <q-icon name="business" size="xs" class="q-mr-xs" />
              Company
            </q-badge>
          </div>
          <div class="text-caption text-grey-7 q-mb-sm">
            {{ match.partner.district }} • Age {{ match.partner.age }}
          </div>

          <q-separator class="q-my-sm" />

          <!-- Savings Information -->
          <div class="savings-section" :class="{ 'green-coin-highlight': match.greenCoinsEarned }">
            <div class="text-subtitle2 text-primary q-mb-xs">
              💰 Your Potential Savings
            </div>
            <div class="savings-amount text-bold" style="color: #21ba45;">
              €{{ formatMoney(Math.abs(match.requesterSavings)) }}/year
            </div>

            <!-- Green Coin Information -->
            <div v-if="match.greenCoinsEarned" class="green-coin-section q-mt-sm">
              <div class="green-coin-badge">
                <q-icon name="toll" color="amber" size="sm" class="q-mr-xs" />
                <span class="text-bold text-amber-9">+{{ formatGreenCoins(match.greenCoinsEarned) }} Green Coins</span>
              </div>
              <div class="text-caption text-grey-8 q-mt-xs">
                Earn {{ formatGreenCoins(match.greenCoinRate) }} Green Coins per kWh shared
              </div>
              <div v-if="match.greenCoinPromotionalText" class="text-caption text-grey-7 q-mt-xs" style="font-style: italic;">
                "{{ match.greenCoinPromotionalText }}"
              </div>
            </div>

            <div class="text-caption text-grey-7 q-mt-sm">
              Partner saves: <span style="color: #21ba45;">€{{ formatMoney(Math.abs(match.partnerSavings)) }}/year</span>
            </div>
          </div>

          <q-separator class="q-my-sm" />

          <!-- Energy Details -->
          <div class="energy-details">
            <div class="detail-row">
              <q-icon name="bolt" color="amber" size="xs" />
              <span class="text-caption">Shareable Energy: {{ formatEnergy(match.shareableEnergyKwh) }} kWh/year</span>
            </div>
            <div v-if="match.energyReceivedFromPartner > 0" class="detail-row">
              <q-icon name="arrow_downward" color="green" size="xs" />
              <span class="text-caption">You receive: {{ formatEnergy(match.energyReceivedFromPartner) }} kWh/year</span>
            </div>
            <div v-if="match.energySoldToPartner > 0" class="detail-row">
              <q-icon name="arrow_upward" color="blue" size="xs" />
              <span class="text-caption">You sell: {{ formatEnergy(match.energySoldToPartner) }} kWh/year</span>
            </div>
          </div>
        </q-card-section>

        <q-card-actions align="right">
          <q-btn flat color="primary" label="View Details" @click.stop="viewPartnerDetail(match)" />
          <q-btn 
            :color="match.hasPendingRequest ? 'positive' : 'primary'" 
            :label="match.hasPendingRequest ? 'Accept & Match' : 'Connect'" 
            :icon="match.hasPendingRequest ? 'check_circle' : undefined"
            @click.stop="connectWithPartner(match)" 
          />
        </q-card-actions>
        </q-card>
      </div>

      <!-- Pagination -->
      <div v-if="totalPages > 1" class="q-mt-md flex flex-center">
        <q-pagination
          v-model="currentPage"
          :max="totalPages"
          :max-pages="7"
          direction-links
          @update:model-value="loadPartners"
        />
      </div>
    </q-tab-panel>

      <!-- Incoming Requests Tab -->
      <q-tab-panel name="incoming">
        <div class="text-h6 q-mb-md">Incoming Requests</div>
        
        <!-- Loading State -->
        <div v-if="loadingRequests" class="text-center q-pa-xl">
          <q-spinner color="primary" size="50px" />
          <div class="q-mt-md text-grey-7">Loading requests...</div>
        </div>

        <!-- No Requests -->
        <q-banner v-else-if="pendingRequests.length === 0" class="bg-grey-2" rounded>
          <template v-slot:avatar>
            <q-icon name="inbox" />
          </template>
          No pending requests at this time.
        </q-banner>

        <!-- Requests List -->
        <transition-group v-else name="request-list" tag="div" class="requests-list">
          <q-card
            v-for="request in pendingRequests"
            :key="request.id"
            class="request-card q-mb-md"
            :class="{ 'processing': processingRequestId === request.id }"
          >
            <q-card-section class="row items-center">
              <q-avatar size="64px" class="q-mr-md">
                <img :src="getPartnerInfo(request).photoUrl" />
              </q-avatar>
              <div class="col">
                <div class="text-h6">
                  {{ getPartnerInfo(request).name }}
                  <q-badge v-if="getPartnerInfo(request).userType === 'COMPANY'" color="blue-grey-8" class="q-ml-xs">
                    <q-icon name="business" size="xs" class="q-mr-xs" />
                    Company
                  </q-badge>
                </div>
                <div class="text-caption text-grey-7">
                  {{ getPartnerInfo(request).district }}
                </div>
                <div class="text-caption text-grey-7">
                  Requested {{ formatDate(request.createdAt) }}
                </div>
              </div>
            </q-card-section>

            <q-separator />

            <q-card-section>
              <div class="row q-gutter-sm">
                <div class="col">
                  <div class="text-caption text-grey-7">Shareable Energy</div>
                  <div class="text-bold">{{ formatEnergy(request.projectedShareableKwh) }} kWh/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Your Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getUserSavings(request))) }}/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Partner Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getPartnerSavings(request))) }}/year</div>
                </div>
              </div>
            </q-card-section>

            <q-card-actions align="right">
              <q-btn 
                flat 
                color="primary" 
                label="Chat" 
                icon="chat"
                @click="openChat(request)"
                :disable="processingRequestId === request.id"
              />
              <q-btn 
                flat 
                color="negative" 
                label="Reject" 
                @click="rejectRequest(request)" 
                :loading="processingRequestId === request.id"
                :disable="processingRequestId === request.id"
              />
              <q-btn 
                color="positive" 
                label="Accept" 
                @click="acceptRequest(request)"
                :loading="processingRequestId === request.id"
                :disable="processingRequestId === request.id"
              />
            </q-card-actions>
          </q-card>
        </transition-group>
      </q-tab-panel>

      <!-- Outgoing/Pending Requests Tab -->
      <q-tab-panel name="outgoing">
        <div class="text-h6 q-mb-md">Pending Requests (Sent by You)</div>
        
        <!-- Loading State -->
        <div v-if="loadingOutgoing" class="text-center q-pa-xl">
          <q-spinner color="primary" size="50px" />
          <div class="q-mt-md text-grey-7">Loading your pending requests...</div>
        </div>

        <!-- No Outgoing Requests -->
        <q-banner v-else-if="outgoingRequests.length === 0" class="bg-grey-2" rounded>
          <template v-slot:avatar>
            <q-icon name="outbox" />
          </template>
          No pending requests. Find partners and send connection requests!
        </q-banner>

        <!-- Outgoing Requests List -->
        <div v-else class="requests-list">
          <q-card
            v-for="request in outgoingRequests"
            :key="request.id"
            class="request-card q-mb-md"
          >
            <q-card-section class="row items-center">
              <q-avatar size="64px" class="q-mr-md">
                <img :src="getPartnerInfo(request).photoUrl" />
              </q-avatar>
              <div class="col">
                <div class="text-h6">
                  {{ getPartnerInfo(request).name }}
                  <q-badge v-if="getPartnerInfo(request).userType === 'COMPANY'" color="blue-grey-8" class="q-ml-xs">
                    <q-icon name="business" size="xs" class="q-mr-xs" />
                    Company
                  </q-badge>
                </div>
                <div class="text-caption text-grey-7">
                  {{ getPartnerInfo(request).district }}
                </div>
                <div class="text-caption text-grey-7">
                  Sent {{ formatDate(request.createdAt) }}
                </div>
                <q-badge color="orange" class="q-mt-xs">
                  <q-icon name="schedule" size="xs" class="q-mr-xs" />
                  Waiting for response
                </q-badge>
              </div>
            </q-card-section>

            <q-separator />

            <q-card-section>
              <div class="row q-gutter-sm">
                <div class="col">
                  <div class="text-caption text-grey-7">Shareable Energy</div>
                  <div class="text-bold">{{ formatEnergy(request.projectedShareableKwh) }} kWh/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Your Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getUserSavings(request))) }}/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Partner Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getPartnerSavings(request))) }}/year</div>
                </div>
              </div>
            </q-card-section>

            <q-card-actions align="right">
              <q-btn 
                flat 
                color="primary" 
                label="Chat" 
                icon="chat"
                @click="openChat(request)"
              />
              <q-btn 
                flat 
                color="negative" 
                label="Cancel Request" 
                @click="cancelOutgoingRequest(request)"
              />
            </q-card-actions>
          </q-card>
        </div>
      </q-tab-panel>

      <!-- Matched Connections Tab -->
      <q-tab-panel name="matched">
        <div class="text-h6 q-mb-md">Your Matched Connections</div>
        
        <!-- Loading State -->
        <div v-if="loadingMatched" class="text-center q-pa-xl">
          <q-spinner color="primary" size="50px" />
          <div class="q-mt-md text-grey-7">Loading connections...</div>
        </div>

        <!-- No Connections -->
        <q-banner v-else-if="matchedConnections.length === 0" class="bg-grey-2" rounded>
          <template v-slot:avatar>
            <q-icon name="people" />
          </template>
          No matched connections yet. Find partners and send connection requests!
        </q-banner>

        <!-- Connections List -->
        <div v-else class="connections-list">
          <q-card
            v-for="connection in matchedConnections"
            :key="connection.id"
            class="connection-card q-mb-md"
          >
            <q-card-section class="row items-center">
              <q-avatar size="64px" class="q-mr-md">
                <img :src="getPartnerInfo(connection).photoUrl" />
              </q-avatar>
              <div class="col">
                <div class="text-h6">
                  {{ getPartnerInfo(connection).name }}
                  <q-badge v-if="getPartnerInfo(connection).userType === 'COMPANY'" color="blue-grey-8" class="q-ml-xs">
                    <q-icon name="business" size="xs" class="q-mr-xs" />
                    Company
                  </q-badge>
                </div>
                <div class="text-caption text-grey-7">
                  {{ getPartnerInfo(connection).district }}
                </div>
                <div class="text-caption text-grey-7">
                  Matched {{ formatDate(connection.matchedAt) }}
                </div>
              </div>
              <q-badge color="positive" label="Active" />
            </q-card-section>

            <q-separator />

            <q-card-section>
              <div class="row q-gutter-sm">
                <div class="col">
                  <div class="text-caption text-grey-7">Shareable Energy</div>
                  <div class="text-bold">{{ formatEnergy(connection.projectedShareableKwh) }} kWh/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Your Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getUserSavings(connection))) }}/year</div>
                </div>
                <div class="col">
                  <div class="text-caption text-grey-7">Partner Savings</div>
                  <div class="text-bold" style="color: #21ba45;">€{{ formatMoney(Math.abs(getPartnerSavings(connection))) }}/year</div>
                </div>
              </div>
            </q-card-section>
          </q-card>
        </div>
      </q-tab-panel>
    </q-tab-panels>

    <!-- Partner Detail Dialog -->
    <q-dialog v-model="detailDialog">
      <q-card style="min-width: 400px; max-width: 600px">
        <q-card-section class="row items-center q-pb-none">
          <div class="text-h6">Partnership Details</div>
          <q-space />
          <q-btn icon="close" flat round dense v-close-popup />
        </q-card-section>

        <q-card-section v-if="selectedMatch">
          <div class="text-center q-mb-md">
            <q-avatar size="80px">
              <img :src="selectedMatch.partner.photoUrl" />
            </q-avatar>
            <div class="text-h6 q-mt-sm">{{ selectedMatch.partner.name }}</div>
            <div class="text-caption text-grey-7">{{ selectedMatch.partner.district }}</div>
            <div class="q-mt-xs">
              <q-badge v-if="selectedMatch.partner.userType === 'COMPANY'" color="blue-grey-8">
                <q-icon name="business" size="xs" class="q-mr-xs" />
                Company Partner
              </q-badge>
              <q-badge v-if="selectedMatch.hasPendingRequest" color="orange" class="q-mt-sm">
                <q-icon name="mail" size="xs" class="q-mr-xs" />
                This partner has sent you a request
              </q-badge>
            </div>
          </div>

          <q-separator class="q-my-md" />

          <!-- Detailed Savings Breakdown -->
          <div class="savings-breakdown">
            <div class="text-subtitle1 text-bold q-mb-md">💰 Financial Benefits</div>
            
            <q-list bordered separator>
              <q-item>
                <q-item-section>
                  <q-item-label>Your Annual Savings</q-item-label>
                  <q-item-label caption>By sharing energy with {{ selectedMatch.partner.name }}</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-bold text-h6" style="color: #21ba45;">
                    €{{ formatMoney(Math.abs(selectedMatch.requesterSavings)) }}
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Partner's Annual Savings</q-item-label>
                  <q-item-label caption>{{ selectedMatch.partner.name }}'s benefit</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-bold text-h6" style="color: #21ba45;">
                    €{{ formatMoney(Math.abs(selectedMatch.partnerSavings)) }}
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Total Shareable Energy</q-item-label>
                  <q-item-label caption>Annual energy that can be shared</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-bold">
                    {{ formatEnergy(selectedMatch.shareableEnergyKwh) }} kWh
                  </q-item-label>
                </q-item-section>
              </q-item>

              <q-item>
                <q-item-section>
                  <q-item-label>Combined Savings</q-item-label>
                  <q-item-label caption>Total benefit for both parties</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-bold text-h6" style="color: #21ba45;">
                    €{{ formatMoney(Math.abs(selectedMatch.requesterSavings) + Math.abs(selectedMatch.partnerSavings)) }}
                  </q-item-label>
                </q-item-section>
              </q-item>

              <!-- Green Coin Rewards -->
              <q-item v-if="selectedMatch.greenCoinsEarned" class="green-coin-item">
                <q-item-section>
                  <q-item-label class="text-bold">
                    <q-icon name="toll" color="amber" size="sm" class="q-mr-xs" />
                    Green Coin Rewards
                  </q-item-label>
                  <q-item-label caption>Bonus incentive from company partner</q-item-label>
                </q-item-section>
                <q-item-section side>
                  <q-item-label class="text-amber-9 text-bold text-h6">
                    {{ formatGreenCoins(selectedMatch.greenCoinsEarned) }}
                  </q-item-label>
                  <q-item-label caption class="text-right">Green Coins/year</q-item-label>
                </q-item-section>
              </q-item>
            </q-list>

            <!-- Green Coin Promotional Text -->
            <div v-if="selectedMatch.greenCoinPromotionalText" class="green-coin-promo q-mt-md">
              <div class="text-subtitle2 text-bold q-mb-xs">
                <q-icon name="toll" color="amber" size="sm" class="q-mr-xs" />
                What You Can Redeem
              </div>
              <div class="promo-text">
                {{ selectedMatch.greenCoinPromotionalText }}
              </div>
              <div class="text-caption text-grey-7 q-mt-xs">
                Rate: {{ formatGreenCoins(selectedMatch.greenCoinRate) }} Green Coins per kWh shared
              </div>
            </div>
          </div>

          <div class="q-mt-md text-caption text-grey-7">
            <q-icon name="info" size="xs" />
            These savings are calculated based on current energy prices and your load curve patterns.
          </div>
        </q-card-section>

        <q-card-actions align="right">
          <q-btn flat label="Close" v-close-popup />
          <q-btn 
            :color="selectedMatch.hasPendingRequest ? 'positive' : 'primary'" 
            :label="selectedMatch.hasPendingRequest ? 'Accept & Match Now' : 'Send Connection Request'" 
            :icon="selectedMatch.hasPendingRequest ? 'check_circle' : undefined"
            @click="connectWithPartner(selectedMatch)" 
          />
        </q-card-actions>
      </q-card>
    </q-dialog>

    <!-- Chat Dialog -->
    <q-dialog v-model="chatDialog" position="right" maximized :z-index="9999">
      <q-card style="width: 100%; max-width: 500px; height: 100%; z-index: 10000;" class="column">
        <q-card-section class="row items-center q-pb-none bg-primary text-white">
          <q-avatar size="40px" class="q-mr-sm">
            <img v-if="selectedChatGroup" :src="getPartnerInfo(selectedChatGroup).photoUrl" />
          </q-avatar>
          <div class="col">
            <div class="text-h6" v-if="selectedChatGroup">{{ getPartnerInfo(selectedChatGroup).name }}</div>
            <div class="text-caption" v-if="selectedChatGroup">{{ getPartnerInfo(selectedChatGroup).district }}</div>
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
          
          <div class="q-mt-sm">
            <q-btn 
              flat 
              dense
              color="negative" 
              label="Reject from Chat" 
              icon="close"
              size="sm"
              @click="rejectFromChat"
              :disable="sendingMessage"
            />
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
import { ref, onMounted, computed } from 'vue'
import { api } from 'boot/axios'
import { useRouter } from 'vue-router'
import { useQuasar } from 'quasar'

const router = useRouter()
const $q = useQuasar()

const activeTab = ref('find')
const loading = ref(false)
const loadingRequests = ref(false)
const loadingOutgoing = ref(false)
const loadingMatched = ref(false)
const error = ref(false)
const errorMessage = ref('')
const noLoadCurveData = ref(false)
const partners = ref([])
const pendingRequests = ref([])
const outgoingRequests = ref([])
const matchedConnections = ref([])
const selectedUserId = ref(null)
const userOptions = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const totalMatches = ref(0)
const detailDialog = ref(false)
const selectedMatch = ref(null)
const processingRequestId = ref(null)
const chatDialog = ref(false)
const selectedChatGroup = ref(null)
const chatMessages = ref([])
const newMessage = ref('')
const loadingChat = ref(false)
const sendingMessage = ref(false)
const chatContainer = ref(null)

const totalPages = computed(() => Math.ceil(totalMatches.value / pageSize.value))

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

async function loadPendingRequests() {
  if (!selectedUserId.value) return

  loadingRequests.value = true
  try {
    const res = await api.get(`/users/${selectedUserId.value}/pending-requests`)
    const allRequests = res.data.pendingRequests || []
    
    // Split into incoming (where current user is user2) and outgoing (where current user is user1)
    pendingRequests.value = allRequests.filter(req => req.user2.id === selectedUserId.value)
    outgoingRequests.value = allRequests.filter(req => req.user1.id === selectedUserId.value)
  } catch (err) {
    console.error('Failed to load pending requests', err)
    pendingRequests.value = []
    outgoingRequests.value = []
  } finally {
    loadingRequests.value = false
  }
}

async function loadMatchedConnections() {
  if (!selectedUserId.value) return

  loadingMatched.value = true
  try {
    const res = await api.get(`/users/${selectedUserId.value}/matched-connections`)
    matchedConnections.value = res.data.matchedConnections || []
  } catch (err) {
    console.error('Failed to load matched connections', err)
    matchedConnections.value = []
  } finally {
    loadingMatched.value = false
  }
}

async function loadPartners() {
  if (!selectedUserId.value) return

  loading.value = true
  error.value = false
  noLoadCurveData.value = false
  errorMessage.value = ''

  try {
    const res = await api.get(`/users/${selectedUserId.value}/potential-partners`, {
      params: {
        page: currentPage.value - 1, // Backend uses 0-based indexing
        size: pageSize.value
      }
    })

    // Don't filter out partners - show all potential partners
    // Sort by requester savings (ascending - lowest first)
    partners.value = (res.data.matches || []).sort((a, b) => a.requesterSavings - b.requesterSavings)
    totalMatches.value = res.data.totalMatches || partners.value.length

    // Check if user has no load curve data
    if (res.data.message && res.data.message.includes('no load curve data')) {
      noLoadCurveData.value = true
    }

  } catch (err) {
    error.value = true
    if (err.response?.data?.message) {
      errorMessage.value = err.response.data.message
      if (errorMessage.value.includes('no load curve data')) {
        noLoadCurveData.value = true
        error.value = false
      }
    } else {
      errorMessage.value = 'Failed to load potential partners'
    }
    console.error('Failed to load partners', err)
  } finally {
    loading.value = false
  }
}

async function refreshAll() {
  // Load requests and matched connections first, then partners
  // This ensures the filtering in loadPartners() works correctly
  await loadPendingRequests()
  await loadMatchedConnections()
  await loadPartners()
}

function formatEnergy(kwh) {
  return kwh.toFixed(2)
}

function formatMoney(amount) {
  return amount.toFixed(2)
}

function formatGreenCoins(coins) {
  if (coins === null || coins === undefined) return '0'
  return coins.toFixed(2)
}

function viewPartnerDetail(match) {
  selectedMatch.value = match
  detailDialog.value = true
}

async function connectWithPartner(match) {
  try {
    const response = await api.post('/sharing-groups/propose', {
      requesterId: selectedUserId.value,
      partnerId: match.partner.id
    })
    
    // Check if it was an auto-acceptance (mutual interest)
    const sharingGroup = response.data.sharingGroup
    const wasAutoAccepted = sharingGroup.status === 'MATCHED'
    
    if (wasAutoAccepted) {
      // Mutual interest - instant match!
      $q.notify({
        type: 'positive',
        message: `🎉 It's a match with ${match.partner.name}!`,
        caption: 'You both wanted to connect. Your partnership is now active!',
        timeout: 3000
      })
      
      // Switch to Matched Connections tab to show the new match
      activeTab.value = 'matched'
    } else {
      // Regular proposal
      $q.notify({
        type: 'positive',
        message: `Connection request sent to ${match.partner.name}!`,
        caption: 'They will be notified of your interest in energy sharing.'
      })
      
      // Switch to Outgoing Requests tab to show the sent request
      activeTab.value = 'outgoing'
    }
    
    detailDialog.value = false
    
    // Refresh all data to update the UI
    await refreshAll()
  } catch (err) {
    $q.notify({
      type: 'negative',
      message: 'Failed to send connection request',
      caption: err.response?.data?.message || 'Please try again later'
    })
    console.error('Failed to propose sharing group', err)
  }
}

async function acceptRequest(request) {
  processingRequestId.value = request.id
  try {
    await api.post(`/sharing-groups/${request.id}/accept`, {
      userId: selectedUserId.value
    })
    
    $q.notify({
      type: 'positive',
      message: 'Connection request accepted!',
      caption: 'You are now matched with this partner.'
    })
    
    // Refresh all data
    await refreshAll()
  } catch (err) {
    $q.notify({
      type: 'negative',
      message: 'Failed to accept request',
      caption: err.response?.data?.message || 'Please try again later'
    })
    console.error('Failed to accept request', err)
  } finally {
    processingRequestId.value = null
  }
}

async function rejectRequest(request) {
  $q.dialog({
    title: 'Reject Request',
    message: `Are you sure you want to reject the connection request from ${getPartnerInfo(request).name}?`,
    cancel: true,
    persistent: true
  }).onOk(async () => {
    processingRequestId.value = request.id
    try {
      await api.post(`/sharing-groups/${request.id}/reject`, {
        userId: selectedUserId.value
      })
      
      $q.notify({
        type: 'info',
        message: 'Connection request rejected',
        caption: 'The request has been removed.'
      })
      
      // Refresh all data
      await refreshAll()
    } catch (err) {
      $q.notify({
        type: 'negative',
        message: 'Failed to reject request',
        caption: err.response?.data?.message || 'Please try again later'
      })
      console.error('Failed to reject request', err)
    } finally {
      processingRequestId.value = null
    }
  })
}

async function cancelOutgoingRequest(request) {
  $q.dialog({
    title: 'Cancel Request',
    message: `Are you sure you want to cancel your connection request to ${getPartnerInfo(request).name}?`,
    cancel: true,
    persistent: true
  }).onOk(async () => {
    try {
      await api.post(`/sharing-groups/${request.id}/reject`, {
        userId: selectedUserId.value
      })
      
      $q.notify({
        type: 'info',
        message: 'Connection request cancelled',
        caption: 'The request has been removed.'
      })
      
      // Refresh all data
      await refreshAll()
    } catch (err) {
      $q.notify({
        type: 'negative',
        message: 'Failed to cancel request',
        caption: err.response?.data?.message || 'Please try again later'
      })
      console.error('Failed to cancel request', err)
    }
  })
}

function getPartnerInfo(sharingGroup) {
  // Determine which user is the partner (not the current user)
  if (sharingGroup.user1.id === selectedUserId.value) {
    return sharingGroup.user2
  } else {
    return sharingGroup.user1
  }
}

function getUserSavings(sharingGroup) {
  // Determine which savings belong to the current user
  if (sharingGroup.user1.id === selectedUserId.value) {
    return sharingGroup.projectedSavingsUser1
  } else {
    return sharingGroup.projectedSavingsUser2
  }
}

function getPartnerSavings(sharingGroup) {
  // Determine which savings belong to the partner
  if (sharingGroup.user1.id === selectedUserId.value) {
    return sharingGroup.projectedSavingsUser2
  } else {
    return sharingGroup.projectedSavingsUser1
  }
}

function formatDate(dateString) {
  if (!dateString) return 'N/A'
  const date = new Date(dateString)
  return date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
}

function goToProfile() {
  router.push(`/profile/${selectedUserId.value}`)
}

async function selectProfile(userId) {
  if (selectedUserId.value === userId) return
  
  selectedUserId.value = userId
  // Save to localStorage
  localStorage.setItem('wthack_current_user_id', userId.toString())
  // Refresh all data
  await refreshAll()
}

async function openChat(sharingGroup) {
  selectedChatGroup.value = sharingGroup
  chatDialog.value = true
  await loadChatMessages()
}

async function loadChatMessages() {
  if (!selectedChatGroup.value) return

  loadingChat.value = true
  try {
    const res = await api.get(`/sharing-groups/${selectedChatGroup.value.id}/chat`, {
      params: {
        requesterId: selectedUserId.value
      }
    })
    chatMessages.value = res.data.messages || []
    
    // Scroll to bottom after messages load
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
  if (!newMessage.value.trim() || !selectedChatGroup.value) return

  sendingMessage.value = true
  try {
    await api.post(`/sharing-groups/${selectedChatGroup.value.id}/chat`, {
      senderId: selectedUserId.value,
      messageText: newMessage.value.trim()
    })

    // Clear input
    newMessage.value = ''

    // Reload messages
    await loadChatMessages()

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

async function rejectFromChat() {
  if (!selectedChatGroup.value) return

  $q.dialog({
    title: 'Reject from Chat',
    message: `Are you sure you want to reject the connection request from ${getPartnerInfo(selectedChatGroup.value).name}?`,
    cancel: true,
    persistent: true
  }).onOk(async () => {
    try {
      await api.post(`/sharing-groups/${selectedChatGroup.value.id}/reject-from-chat`, {
        userId: selectedUserId.value
      })

      $q.notify({
        type: 'info',
        message: 'Connection request rejected',
        caption: 'The request has been removed.'
      })

      // Close chat dialog
      chatDialog.value = false
      selectedChatGroup.value = null

      // Refresh all data
      await refreshAll()
    } catch (err) {
      $q.notify({
        type: 'negative',
        message: 'Failed to reject request',
        caption: err.response?.data?.message || 'Please try again later'
      })
      console.error('Failed to reject from chat', err)
    }
  })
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

onMounted(async () => {
  await loadUsers()
  if (selectedUserId.value) {
    await refreshAll()
  }
})
</script>

<style scoped>
.partners-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  margin-top: 16px;
}

.partner-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
  cursor: pointer;
}

.partner-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.partner-card.has-pending-request {
  border: 3px solid #ff9800;
  box-shadow: 0 4px 16px rgba(255, 152, 0, 0.3);
}

.partner-card.has-pending-request:hover {
  box-shadow: 0 8px 24px rgba(255, 152, 0, 0.4);
}

.partner-img {
  position: relative;
}

.savings-section {
  background: linear-gradient(135deg, #f5f7fa 0%, #e8f5e9 100%);
  padding: 12px;
  border-radius: 8px;
}

.savings-section.green-coin-highlight {
  background: linear-gradient(135deg, #fff8e1 0%, #e8f5e9 100%);
  border: 2px solid #ffc107;
}

.green-coin-section {
  background: rgba(255, 193, 7, 0.1);
  padding: 8px;
  border-radius: 6px;
  border-left: 3px solid #ffc107;
}

.green-coin-badge {
  display: flex;
  align-items: center;
  font-size: 1.1rem;
}

.green-coin-item {
  background: rgba(255, 193, 7, 0.08);
  border-left: 4px solid #ffc107;
}

.green-coin-promo {
  background: linear-gradient(135deg, #fff8e1 0%, #ffecb3 100%);
  padding: 16px;
  border-radius: 8px;
  border: 2px solid #ffc107;
}

.promo-text {
  font-size: 0.95rem;
  line-height: 1.5;
  color: #424242;
  padding: 8px;
  background: white;
  border-radius: 4px;
}

.savings-amount {
  font-size: 1.5rem;
}

.energy-details {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.savings-breakdown {
  background: #f5f7fa;
  padding: 16px;
  border-radius: 8px;
}

.requests-list,
.connections-list {
  margin-top: 16px;
}

.request-card,
.connection-card {
  border-radius: 12px;
  transition: box-shadow 0.2s;
}

.request-card:hover,
.connection-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.request-card.processing {
  opacity: 0.6;
  pointer-events: none;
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

/* Transition animations for request list */
.request-list-enter-active,
.request-list-leave-active {
  transition: all 0.5s ease;
}

.request-list-enter-from {
  opacity: 0;
  transform: translateX(-30px);
}

.request-list-leave-to {
  opacity: 0;
  transform: translateX(30px);
}

.request-list-move {
  transition: transform 0.5s ease;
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

@media (max-width: 640px) {
  .partners-grid {
    grid-template-columns: 1fr;
  }
  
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
