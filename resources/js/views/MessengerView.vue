<template>
    <div class="max-w-5xl mx-auto px-2 md:px-6 py-4 h-[calc(100vh-5.5rem)]">
        <div class="sb-card h-full flex overflow-hidden">
            <!-- Left Conversation List -->
            <div
                class="w-full md:w-80 border-e-2 border-blue-300 dark:border-slate-800 flex flex-col shrink-0"
                :class="activeConv ? 'hidden md:flex' : 'flex'">
                <div class="p-4 border-b-2 border-blue-200 dark:border-slate-800 bg-blue-50/60 dark:bg-slate-800 flex items-center justify-between">
                    <h2 class="font-extrabold text-base text-blue-800 dark:text-blue-300">{{ $t('messenger_title') }}</h2>
                </div>

                <div class="flex-1 overflow-y-auto divide-y divide-blue-100 dark:divide-slate-800">
                    <div v-if="conversations.length === 0" class="p-6 text-center text-xs text-slate-500">
                        {{ $t('no_conversations') }}
                    </div>

                    <button
                        v-for="c in conversations"
                        :key="c.id"
                        @click="selectConversation(c.id)"
                        class="w-full text-start p-3.5 flex items-center justify-between gap-3 hover:bg-blue-50/70 dark:hover:bg-slate-800 transition"
                        :class="activeConv && activeConv.id === c.id ? 'bg-blue-100/80 dark:bg-slate-800' : ''">
                        <div class="flex items-center gap-3 min-w-0">
                            <div class="relative shrink-0">
                                <img :src="$avatar(c.partner.avatar, c.partner.name)" class="w-11 h-11 rounded-full object-cover border-2 border-blue-500">
                                <span
                                    class="absolute bottom-0 right-0 w-3 h-3 rounded-full border-2 border-white dark:border-slate-900"
                                    :class="c.partner.is_online ? 'bg-green-500' : 'bg-slate-400'"></span>
                            </div>
                            <div class="min-w-0">
                                <p class="text-sm font-extrabold text-slate-900 dark:text-white truncate">{{ c.partner.name }}</p>
                                <p v-if="c.last_message" class="text-xs truncate" :class="c.unread_count > 0 ? 'font-extrabold text-blue-700 dark:text-blue-300' : 'text-slate-500'">
                                    {{ c.last_message.body || ('📷 ' + $t('photo_message')) }}
                                </p>
                            </div>
                        </div>

                        <div class="flex flex-col items-end gap-1 shrink-0">
                            <span v-if="c.last_message" class="text-[10px] text-slate-400">{{ $timeAgo(c.last_message.created_at) }}</span>
                            <span v-if="c.unread_count > 0" class="px-2 py-0.5 text-[10px] font-extrabold rounded-full bg-blue-600 text-white">
                                {{ c.unread_count }}
                            </span>
                        </div>
                    </button>
                </div>
            </div>

            <!-- Right Active Chat Window -->
            <div class="flex-1 flex flex-col min-w-0" :class="!activeConv ? 'hidden md:flex' : 'flex'">
                <template v-if="activeConv">
                    <!-- Chat Header -->
                    <div class="px-4 py-3 border-b-2 border-blue-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex items-center justify-between gap-3">
                        <div class="flex items-center gap-3 min-w-0">
                            <button @click="activeConv = null" class="md:hidden sb-btn-outline px-2.5 py-1 text-xs">&larr;</button>
                            <router-link :to="'/users/' + activeConv.partner.id" class="flex items-center gap-2.5 min-w-0">
                                <div class="relative shrink-0">
                                    <img :src="$avatar(activeConv.partner.avatar, activeConv.partner.name)" class="w-10 h-10 rounded-full object-cover border-2 border-blue-500">
                                    <span
                                        class="absolute bottom-0 right-0 w-3 h-3 rounded-full border-2 border-white"
                                        :class="activeConv.partner.is_online ? 'bg-green-500' : 'bg-slate-400'"></span>
                                </div>
                                <div class="min-w-0">
                                    <p class="text-sm font-extrabold truncate">{{ activeConv.partner.name }}</p>
                                    <p class="text-[11px] font-semibold" :class="activeConv.partner.is_online ? 'text-green-600' : 'text-slate-400'">
                                        {{ activeConv.partner.is_online ? $t('online') : $t('offline') }}
                                    </p>
                                </div>
                            </router-link>
                        </div>

                        <button @click="deleteCurrentConversation" class="sb-btn-danger text-xs py-1.5 px-3">
                            🗑️ {{ $t('delete_conversation') }}
                        </button>
                    </div>

                    <!-- Messages Scroll Area -->
                    <div ref="messagesBox" class="flex-1 overflow-y-auto p-4 space-y-3 bg-blue-50/30 dark:bg-slate-900/50">
                        <div
                            v-for="msg in messages"
                            :key="msg.id"
                            class="flex flex-col"
                            :class="msg.sender_id === (authUser && authUser.id) ? 'items-end' : 'items-start'">
                            <div
                                class="max-w-[78%] rounded-2xl px-4 py-2.5 border-2 shadow-sm space-y-2"
                                :class="msg.sender_id === (authUser && authUser.id)
                                    ? 'bg-blue-600 text-white border-blue-700'
                                    : 'bg-white dark:bg-slate-800 text-slate-800 dark:text-slate-100 border-blue-300 dark:border-blue-700'">
                                <img v-if="msg.image" :src="msg.image" class="rounded-xl max-h-64 object-contain">
                                <p v-if="msg.body" class="text-sm whitespace-pre-line break-words">{{ msg.body }}</p>
                            </div>

                            <div class="flex items-center gap-1.5 mt-1 px-1 text-[10px] text-slate-400 font-semibold">
                                <span>{{ $timeAgo(msg.created_at) }}</span>
                                <span v-if="msg.sender_id === (authUser && authUser.id)">
                                    · {{ msg.is_read ? '✓✓ ' + $t('seen') : '✓ ' + $t('sent') }}
                                </span>
                            </div>
                        </div>
                    </div>

                    <!-- Image Attachment Preview -->
                    <div v-if="imageAttachment" class="px-4 py-2 border-t border-blue-200 dark:border-slate-800 bg-blue-50 dark:bg-slate-800 flex items-center justify-between">
                        <img :src="imageAttachment" class="h-14 rounded-lg border border-blue-400">
                        <button @click="imageAttachment = null" class="text-red-600 font-extrabold text-lg">&times;</button>
                    </div>

                    <!-- Message Composer -->
                    <form @submit.prevent="sendMessage" class="p-3 border-t-2 border-blue-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex items-center gap-2">
                        <label class="sb-btn-outline px-3 py-2 cursor-pointer shrink-0">
                            📷
                            <input type="file" accept="image/*" class="hidden" @change="onPickImage">
                        </label>
                        <input
                            v-model="draft"
                            type="text"
                            :placeholder="$t('type_message')"
                            class="sb-input py-2">
                        <button
                            type="submit"
                            :disabled="sending || (!draft.trim() && !imageAttachment)"
                            class="sb-btn-primary px-4 py-2 shrink-0">
                            {{ $t('send') }}
                        </button>
                    </form>
                </template>

                <div v-else class="flex-1 flex items-center justify-center p-8 text-center text-sm font-bold text-slate-500">
                    {{ $t('select_conversation') }}
                </div>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'MessengerView',
    data() {
        return {
            conversations: [],
            activeConv: null,
            messages: [],
            draft: '',
            imageAttachment: null,
            sending: false,
            chatTimer: null,
        };
    },
    computed: {
        ...mapGetters(['authUser']),
    },
    async mounted() {
        await this.loadConversations();
        if (this.$route.params.userId) {
            await this.openDirectWithUser(Number(this.$route.params.userId));
        }

        this.chatTimer = setInterval(() => {
            if (!document.hidden) {
                this.pollChatDelta();
            }
        }, 2500);
    },
    beforeDestroy() {
        this.$store.commit('SET_ACTIVE_CONVERSATION', 0);
        if (this.chatTimer) clearInterval(this.chatTimer);
    },
    methods: {
        async loadConversations() {
            const { data } = await axios.get('/api/conversations');
            this.conversations = data.conversations || [];
        },
        async openDirectWithUser(userId) {
            try {
                const { data } = await axios.post('/api/conversations/direct', { user_id: userId });
                this.activeConv = data.conversation;
                this.messages = data.messages || [];
                this.$store.commit('SET_ACTIVE_CONVERSATION', this.activeConv ? this.activeConv.id : 0);
                await this.loadConversations();
                this.scrollToBottom();
                this.$store.dispatch('fetchMe');
            } catch (e) {}
        },
        async selectConversation(convId) {
            const { data } = await axios.get(`/api/conversations/${convId}/messages`);
            this.activeConv = data.conversation;
            this.messages = data.messages || [];
            this.$store.commit('SET_ACTIVE_CONVERSATION', convId);
            await this.loadConversations();
            this.scrollToBottom();
            this.$store.dispatch('fetchMe');
        },
        async onPickImage(e) {
            const file = e.target.files && e.target.files[0];
            if (!file) return;
            this.imageAttachment = await compressImageToDataUrl(file, 1000, 0.82);
        },
        async sendMessage() {
            if (!this.activeConv || this.sending) return;
            if (!this.draft.trim() && !this.imageAttachment) return;

            this.sending = true;
            try {
                const { data } = await axios.post(`/api/conversations/${this.activeConv.id}/messages`, {
                    body: this.draft,
                    image: this.imageAttachment,
                });
                this.messages.push(data.message);
                this.draft = '';
                this.imageAttachment = null;
                this.scrollToBottom();
                await this.loadConversations();
            } catch (e) {
            } finally {
                this.sending = false;
            }
        },
        async pollChatDelta() {
            if (!this.activeConv) {
                await this.loadConversations();
                return;
            }
            const lastId = this.messages.length > 0 ? this.messages[this.messages.length - 1].id : 0;
            try {
                const { data } = await axios.get('/api/realtime/sync', {
                    params: {
                        active_conversation_id: this.activeConv.id,
                        since_message_id: lastId,
                    },
                });

                if (data.counts) {
                    this.$store.commit('SET_COUNTS', data.counts);
                }

                const ac = data.active_conversation;
                if (ac) {
                    if (typeof ac.partner_online === 'boolean') {
                        this.activeConv.partner.is_online = ac.partner_online;
                    }
                    if (ac.read_message_ids && ac.read_message_ids.length > 0) {
                        const readSet = new Set(ac.read_message_ids);
                        this.messages.forEach((m) => {
                            if (readSet.has(m.id)) {
                                m.is_read = true;
                            }
                        });
                    }
                    if (ac.new_messages && ac.new_messages.length > 0) {
                        const existingIds = new Set(this.messages.map((m) => m.id));
                        let added = false;
                        ac.new_messages.forEach((nm) => {
                            if (!existingIds.has(nm.id)) {
                                this.messages.push(nm);
                                added = true;
                            }
                        });
                        if (added) {
                            this.scrollToBottom();
                            await this.loadConversations();
                        }
                    }
                }
            } catch (e) {}
        },
        async deleteCurrentConversation() {
            if (!this.activeConv) return;
            await axios.delete(`/api/conversations/${this.activeConv.id}`);
            this.activeConv = null;
            this.messages = [];
            this.$store.commit('SET_ACTIVE_CONVERSATION', 0);
            await this.loadConversations();
        },
        scrollToBottom() {
            this.$nextTick(() => {
                const el = this.$refs.messagesBox;
                if (el) {
                    el.scrollTop = el.scrollHeight;
                }
            });
        },
    },
};
</script>
