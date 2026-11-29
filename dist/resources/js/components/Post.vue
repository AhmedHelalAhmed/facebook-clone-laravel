<template>
    <article class="sb-card-subtle w-full max-w-2xl overflow-hidden">
        <!-- Header -->
        <div class="p-4 md:p-5">
            <div class="flex items-start justify-between gap-3">
                <div class="flex items-center gap-3 min-w-0">
                    <!-- Page or User Avatar -->
                    <router-link :to="actorLink" class="shrink-0">
                        <img
                            :src="actorAvatar"
                            alt="avatar"
                            class="w-11 h-11 rounded-full object-cover border-2 border-blue-500">
                    </router-link>

                    <div class="min-w-0">
                        <div class="flex flex-wrap items-center gap-1.5 text-sm">
                            <router-link :to="actorLink" class="font-extrabold text-slate-900 dark:text-white hover:text-blue-600 truncate">
                                {{ actorName }}
                            </router-link>

                            <span v-if="localPost.shared_post" class="text-xs font-semibold text-slate-500">
                                {{ $t('shared_a_post') }}
                            </span>

                            <template v-if="localPost.group">
                                <span class="text-xs text-slate-400">&▸;</span>
                                <router-link :to="'/groups/' + localPost.group.id" class="text-xs font-extrabold text-blue-600 hover:underline">
                                    {{ localPost.group.name }}
                                </router-link>
                            </template>
                        </div>

                        <div class="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                            <span>{{ $timeAgo(localPost.created_at) }}</span>
                            <span v-if="localPost.edited_at">· {{ $t('edited') }}</span>
                            <span>· {{ localPost.visibility === 'friends' ? '👥 ' + $t('visibility_friends') : '🌍 ' + $t('visibility_public') }}</span>
                            <span v-if="localPost.is_pinned" class="px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 dark:bg-amber-900/60 dark:text-amber-300 font-extrabold text-[10px]">
                                📌 {{ $t('pinned_badge') }}
                            </span>
                            <span v-if="localPost.comments_locked" class="px-2 py-0.5 rounded-full bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-300 font-extrabold text-[10px]">
                                🔒 {{ $t('comments_locked_badge') }}
                            </span>
                        </div>
                    </div>
                </div>

                <!-- Save / Report / Edit / Delete Controls (Authenticated Only) -->
                <div v-if="$store.getters.authUser" class="flex flex-wrap items-center gap-1.5 shrink-0">
                    <button
                        @click="toggleSavePost"
                        :title="$t('save_post')"
                        class="px-2 py-1 rounded-lg text-xs font-bold border transition"
                        :class="localPost.saved_by_me ? 'bg-blue-600 text-white border-blue-700' : 'text-blue-700 dark:text-blue-300 bg-blue-50 dark:bg-slate-800 border-blue-300 dark:border-blue-700 hover:border-blue-500'">
                        🔖 {{ localPost.saved_by_me ? $t('saved_post') : $t('save_post') }}
                    </button>
                    <button
                        v-if="!localPost.can_edit"
                        @click="reportPost"
                        :title="$t('report_btn')"
                        class="px-2 py-1 rounded-lg text-xs font-bold text-amber-700 dark:text-amber-300 bg-amber-50 dark:bg-slate-800 border border-amber-300 dark:border-amber-700 hover:bg-amber-100">
                        🚩
                    </button>
                    <button
                        v-if="localPost.can_edit"
                        @click="startEdit"
                        class="px-2.5 py-1 rounded-lg text-xs font-bold text-blue-700 dark:text-blue-300 bg-blue-50 dark:bg-slate-800 border border-blue-300 dark:border-blue-700 hover:border-blue-500">
                        {{ $t('edit_post') }}
                    </button>
                    <button
                        v-if="localPost.can_delete"
                        @click="confirmDelete"
                        class="px-2.5 py-1 rounded-lg text-xs font-bold text-red-600 bg-red-50 dark:bg-red-900/40 border border-red-300 dark:border-red-800 hover:bg-red-100">
                        {{ $t('delete_post') }}
                    </button>
                </div>
            </div>

            <!-- Inline Edit Mode -->
            <div v-if="editing" class="mt-4 space-y-2.5 p-3 rounded-xl bg-blue-50/50 dark:bg-slate-800 border-2 border-blue-300 dark:border-blue-700">
                <textarea v-model="editBody" rows="3" class="sb-input resize-none"></textarea>
                <div class="flex items-center justify-between gap-2">
                    <select v-if="!localPost.page" v-model="editVisibility" class="text-xs font-bold px-2.5 py-1.5 rounded-lg bg-white dark:bg-slate-900 border border-blue-300">
                        <option value="public">🌍 {{ $t('visibility_public') }}</option>
                        <option value="friends">👥 {{ $t('visibility_friends') }}</option>
                    </select>
                    <div class="flex items-center gap-2">
                        <button @click="editing = false" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('cancel') }}</button>
                        <button @click="saveEdit" class="sb-btn-primary text-xs py-1.5 px-3">{{ $t('save_changes') }}</button>
                    </div>
                </div>
            </div>

            <!-- Post Body -->
            <p v-else-if="localPost.body" class="mt-3.5 text-sm md:text-base text-slate-800 dark:text-slate-100 whitespace-pre-line break-words leading-relaxed">
                {{ localPost.body }}
            </p>

            <!-- Embedded Shared Post -->
            <div v-if="localPost.shared_post" class="mt-3 p-3.5 rounded-xl border-2 border-blue-300 dark:border-blue-700 bg-blue-50/40 dark:bg-slate-800/70 space-y-2">
                <div class="flex items-center gap-2">
                    <img
                        :src="$avatar(sharedActorAvatar, sharedActorName)"
                        class="w-7 h-7 rounded-full object-cover border border-blue-400">
                    <div>
                        <p class="text-xs font-extrabold text-slate-900 dark:text-white">{{ sharedActorName }}</p>
                        <p class="text-[10px] text-slate-400">{{ $timeAgo(localPost.shared_post.created_at) }}</p>
                    </div>
                </div>
                <p v-if="localPost.shared_post.body" class="text-xs md:text-sm text-slate-700 dark:text-slate-200 whitespace-pre-line">
                    {{ localPost.shared_post.body }}
                </p>
                <img v-if="localPost.shared_post.image" :src="localPost.shared_post.image" class="rounded-lg max-h-80 w-full object-cover border border-blue-200">
                <video v-if="localPost.shared_post.video" :src="localPost.shared_post.video" controls class="rounded-lg max-h-80 w-full bg-black"></video>
            </div>
        </div>

        <!-- Post Media -->
        <div v-if="localPost.image" class="border-y-2 border-blue-100 dark:border-slate-800 bg-slate-100 dark:bg-slate-900">
            <img :src="localPost.image" alt="post media" class="w-full max-h-[500px] object-contain mx-auto">
        </div>

        <div v-if="localPost.video" class="border-y-2 border-blue-100 dark:border-slate-800 bg-black">
            <video :src="localPost.video" controls class="w-full max-h-[500px] mx-auto"></video>
        </div>

        <!-- Real Counters Bar -->
        <div class="px-5 py-2.5 flex items-center justify-between text-xs font-bold text-slate-600 dark:text-slate-300 bg-blue-50/40 dark:bg-slate-800/50 border-t-2 border-blue-100 dark:border-slate-800">
            <span>👍 {{ $t('likes_count', { count: localPost.likes_count }) }}</span>
            <div class="flex items-center gap-3">
                <button v-if="$store.getters.authUser" @click="showComments = !showComments" class="hover:text-blue-600">
                    {{ $t('comments_count', { count: localPost.comments_count }) }}
                </button>
                <span v-else>{{ $t('comments_count', { count: localPost.comments_count }) }}</span>
                <span v-if="localPost.shares_count > 0">
                    {{ $t('shares_count', { count: localPost.shares_count }) }}
                </span>
            </div>
        </div>

        <!-- Action Buttons (Members Only; Guests strictly browse only!) -->
        <div v-if="$store.getters.authUser" class="grid grid-cols-3 gap-2 p-2.5 border-t-2 border-blue-200 dark:border-slate-800 bg-white dark:bg-slate-900">
            <button
                @click="toggleLike"
                class="flex items-center justify-center gap-1.5 py-2 rounded-xl text-xs md:text-sm font-extrabold border-2 transition"
                :class="localPost.liked_by_me ? 'bg-blue-600 text-white border-blue-700' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <span>👍</span>
                <span>{{ localPost.liked_by_me ? $t('liked') : $t('like') }}</span>
            </button>

            <button
                @click="showComments = !showComments"
                class="flex items-center justify-center gap-1.5 py-2 rounded-xl text-xs md:text-sm font-extrabold text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-2 border-blue-200 dark:border-blue-800 hover:border-blue-500 transition">
                <span>💬</span>
                <span>{{ $t('comment') }}</span>
            </button>

            <button
                @click="showShareModal = !showShareModal"
                class="flex items-center justify-center gap-1.5 py-2 rounded-xl text-xs md:text-sm font-extrabold text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-2 border-blue-200 dark:border-blue-800 hover:border-blue-500 transition">
                <span>↗️</span>
                <span>{{ $t('share') }}</span>
            </button>
        </div>
        <div v-else class="px-4 py-2 border-t border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 flex items-center justify-between text-[11px] font-bold text-slate-500">
            <span>👁️ {{ $store.state.locale === 'ar' ? 'التعليقات والتفاعل متاحة للأعضاء المسجلين فقط' : 'Commentaires et interactions réservés aux membres inscrits' }}</span>
            <a href="/login" class="text-blue-600 dark:text-blue-400 font-extrabold hover:underline">{{ $store.state.locale === 'ar' ? 'دخول' : 'Connexion' }}</a>
        </div>

        <!-- Share Box -->
        <div v-if="$store.getters.authUser && showShareModal" class="p-4 border-t-2 border-blue-200 dark:border-slate-800 bg-blue-50/60 dark:bg-slate-800 space-y-2.5">
            <p class="text-xs font-extrabold text-blue-800 dark:text-blue-300">{{ $t('share_post_title') }}</p>
            <input v-model="shareCaption" type="text" :placeholder="$t('share_placeholder')" class="sb-input py-2 text-xs">
            <div class="flex items-center justify-end gap-2">
                <button @click="showShareModal = false" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('cancel') }}</button>
                <button @click="submitShare" :disabled="sharing" class="sb-btn-primary text-xs py-1.5 px-4">{{ $t('share_now') }}</button>
            </div>
        </div>

        <!-- Comments Thread (Authenticated Members ONLY) -->
        <CommentThread
            v-if="$store.getters.authUser && showComments"
            :post-id="localPost.id"
            :comments-locked="!!localPost.comments_locked"
            @count-updated="(c) => (localPost.comments_count = c)" />
    </article>
</template>

<script>
import CommentThread from './CommentThread';

export default {
    name: 'Post',
    components: { CommentThread },
    props: {
        post: { type: Object, required: true },
        defaultOpenComments: { type: Boolean, default: false },
    },
    data() {
        return {
            localPost: { ...this.post },
            showComments: this.defaultOpenComments,
            editing: false,
            editBody: '',
            editVisibility: 'public',
            showShareModal: false,
            shareCaption: '',
            sharing: false,
        };
    },
    watch: {
        post(next) {
            this.localPost = { ...next };
        },
    },
    computed: {
        actorName() {
            if (this.localPost.page) return this.localPost.page.name;
            return (this.localPost.author && this.localPost.author.name) || 'SETIFBOOK';
        },
        actorAvatar() {
            if (this.localPost.page) {
                return this.$avatar(this.localPost.page.avatar, this.localPost.page.name);
            }
            return this.$avatar(this.localPost.author && this.localPost.author.avatar, this.actorName);
        },
        actorLink() {
            if (this.localPost.page) return '/pages/' + this.localPost.page.id;
            return '/users/' + ((this.localPost.author && this.localPost.author.id) || '');
        },
        sharedActorName() {
            if (!this.localPost.shared_post) return '';
            if (this.localPost.shared_post.page) return this.localPost.shared_post.page.name;
            return (this.localPost.shared_post.author && this.localPost.shared_post.author.name) || '';
        },
        sharedActorAvatar() {
            if (!this.localPost.shared_post) return null;
            if (this.localPost.shared_post.page) return this.localPost.shared_post.page.avatar;
            return this.localPost.shared_post.author && this.localPost.shared_post.author.avatar;
        },
    },
    methods: {
        async toggleSavePost() {
            try {
                const { data } = await axios.post(`/api/posts/${this.localPost.id}/save`);
                this.$set(this.localPost, 'saved_by_me', data.saved_by_me);
                this.$emit('post-saved-changed', { id: this.localPost.id, saved: data.saved_by_me });
            } catch (e) {}
        },
        reportPost() {
            this.$store.dispatch('openReportModal', {
                targetType: 'post',
                targetId: this.localPost.id,
                targetTitle: (this.localPost.body || this.actorName).slice(0, 80),
            });
        },
        async toggleLike() {
            try {
                const { data } = await axios.post(`/api/posts/${this.localPost.id}/like`);
                this.localPost.liked_by_me = data.liked_by_me;
                this.localPost.likes_count = data.likes_count;
            } catch (e) {}
        },
        startEdit() {
            this.editBody = this.localPost.body || '';
            this.editVisibility = this.localPost.visibility || 'public';
            this.editing = true;
        },
        async saveEdit() {
            try {
                const { data } = await axios.put(`/api/posts/${this.localPost.id}`, {
                    body: this.editBody,
                    visibility: this.editVisibility,
                });
                this.localPost = data.post;
                this.editing = false;
            } catch (e) {}
        },
        async confirmDelete() {
            if (!window.confirm(this.$t('confirm_delete_post'))) return;
            try {
                await axios.delete(`/api/posts/${this.localPost.id}`);
                this.$emit('post-deleted', this.localPost.id);
            } catch (e) {}
        },
        async submitShare() {
            if (this.sharing) return;
            this.sharing = true;
            try {
                const { data } = await axios.post(`/api/posts/${this.localPost.id}/share`, {
                    body: this.shareCaption,
                    visibility: 'public',
                });
                this.localPost.shares_count = data.original_shares_count;
                this.shareCaption = '';
                this.showShareModal = false;
                this.$emit('post-shared', data.post);
            } catch (e) {
            } finally {
                this.sharing = false;
            }
        },
    },
};
</script>
