<template>
  <div>
    <q-dialog v-if="!inline" v-model="show" persistent>
      <q-card style="min-width:320px; max-width:680px">
        <q-card-section>
          <div class="row items-center justify-between">
            <div>
              <div class="text-h6">{{ profile.name }} <span class="text-subtitle2">{{ profile.age }}</span></div>
              <div class="text-caption">{{ profile.district }} • {{ profile.energy }} kWh/mo • <span v-if="profile.pricePerKwh">€{{ Number(profile.pricePerKwh).toFixed(3) }}/kWh</span></div>
            </div>
            <q-avatar size="72px"><img :src="profile.photo" /></q-avatar>
          </div>
        </q-card-section>

        <q-separator />

        <q-card-section>
          <div class="q-mb-md">Sample bio: Interested in forming small energy-sharing groups near {{ profile.district }}.</div>
          <div class="text-caption q-mt-xs" v-if="profile.pricePerKwh">Estimated price: €{{ Number(profile.pricePerKwh).toFixed(3) }} / kWh</div>
          <div class="row items-center q-gutter-sm">
            <q-btn color="primary" unelevated label="Connect" @click="onConnect" />
            <q-btn color="secondary" flat label="Message" @click="onMessage" />
            <q-btn flat label="Copy ID" @click="copyId" />
            <q-btn flat label="View Profile" @click="viewProfile" />
          </div>
        </q-card-section>

        <q-card-actions align="right">
          <q-btn flat label="Close" @click="close" />
        </q-card-actions>
      </q-card>
    </q-dialog>

    <q-card v-else class="profile-inline-card" style="width:100%; max-width:680px">
      <q-card-section>
        <div class="row items-center justify-between">
          <div>
            <div class="text-h6">{{ profile?.name || '—' }} <span class="text-subtitle2">{{ profile?.age || '' }}</span></div>
            <div class="text-caption">{{ profile?.district || '' }} • {{ profile?.energy || '' }} kWh/mo • <span v-if="profile?.pricePerKwh">€{{ Number(profile.pricePerKwh).toFixed(3) }}/kWh</span></div>
          </div>
          <q-avatar size="72px"><img :src="profile?.photo" /></q-avatar>
        </div>
      </q-card-section>

      <q-separator />

      <q-card-section>
        <div class="q-mb-md">Sample bio: Interested in forming small energy-sharing groups near {{ profile?.district || 'your area' }}.</div>
        <div class="text-caption q-mt-xs" v-if="profile?.pricePerKwh">Estimated price: €{{ Number(profile.pricePerKwh).toFixed(3) }} / kWh</div>
        <div class="row items-center q-gutter-sm">
          <q-btn color="primary" unelevated label="Connect" @click="onConnect" />
          <q-btn color="secondary" flat label="Message" @click="onMessage" />
          <q-btn flat label="Copy ID" @click="copyId" />
          <q-btn flat label="View Profile" @click="viewProfile" />
        </div>
      </q-card-section>
    </q-card>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useQuasar } from 'quasar'
const props = defineProps({ modelValue: Boolean, profile: Object, inline: { type: Boolean, default: false } })
const emit = defineEmits(['update:modelValue','connect','message','close'])
import { useRouter } from 'vue-router'
const $q = useQuasar()
const router = useRouter()
const show = ref(!!props.modelValue)

watch(() => props.modelValue, v => { if (!props.inline) show.value = v })
watch(show, v => emit('update:modelValue', v))

function close() { if (!props.inline) show.value = false; emit('close') }
function onConnect() { emit('connect', props.profile); $q.notify({ type: 'positive', message: 'Connection request sent' }); }
function onMessage() { emit('message', props.profile); $q.notify({ type: 'info', message: 'Messaging is not implemented yet' }); }
function copyId() { navigator.clipboard?.writeText(String(props.profile.id || '')); $q.notify({ message: 'ID copied' }) }
function viewProfile() {
  show.value = false
  const id = props.profile?.id
  if (id) router.push({ path: `/profile/${id}` })
}
</script>

<style scoped>
.text-caption { color: rgba(0,0,0,0.65) }
</style>
