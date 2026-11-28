<template>
    <div class="border-t-2 border-blue-200 dark:border-slate-800 bg-blue-50/30 dark:bg-slate-900/60 p-4 space-y-4">
        <div v-if="commentsLocked" class="p-2.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-center text-xs font-bold text-slate-600 dark:text-slate-300">
            🔒 {{ $t('comments_locked_badge') }}
        </div>

        <!-- New Top-Level Comment Input -->
        <form v-else @submit.prevent="submitComment(null)" class="flex items-center gap-2.5">
            <img
                v-if="authUser"
                :src="$avatar(authUser.avatar, authUser.name)"
                class="w-8 h-8 rounded-full object-cover border-2 border-blue-500 shrink-0">
            <input
                v-model="newCommentBody"
                type="text"
                :placeholder="$t('write_comment')"
                class="sb-input py-2 text-xs">
            <button
                type="submit"
                :disabled="submitting || !newCommentBody.trim()"
                class="sb-btn-primary text-xs py-2 px-3.5 shrink-0">
                {{ $t('send') }}
            </button>
        </form>

        <div v-if="loading" class="text-xs font-bold text-blue-600 text-center py-2">
            {{ $t('loading') }}
        </div>

        <div v-else-if="comments.length === 0" class="text-xs text-slate-500 dark:text-slate-400 text-center py-2">
            {{ $t('no_comments_yet') }}
        </div>

        <!-- Comments List -->
        <div v-else class="space-y-3">
            <div v-for="comment in comments" :key="comment.id" class="space-y-2">
                <!-- Single Comment Item -->
                <div class="flex items-start gap-2.5">
                    <router-link :to="'/users/' + (comment.author ? comment.author.id : '')">
                        <img
                            :src="$avatar(comment.author && comment.author.avatar, comment.author && comment.author.name)"
                            class="w-8 h-8 rounded-full object-cover border-2 border-blue-400 shrink-0">
                    </router-link>

                    <div class="flex-1 min-w-0">
                        <div class="p-3 rounded-2xl bg-white dark:bg-slate-800 border-2 border-blue-200 dark:border-blue-800">
                            <div class="flex items-center justify-between gap-2">
                                <router-link
                                    :to="'/users/' + (comment.author ? comment.author.id : '')"
                                    class="text-xs font-extrabold text-slate-900 dark:text-white hover:text-blue-600">
                                    {{ comment.author ? comment.author.name : '' }}
                                </router-link>
                                <span class="text-[11px] text-slate-400">
                                    {{ $timeAgo(comment.created_at) }}
                                    <span v-if="comment.edited_at"> · {{ $t('edited') }}</span>
                                </span>
                            </div>

                            <div v-if="editingId === comment.id" class="mt-2 flex items-center gap-2">
                                <input v-model="editingBody" type="text" class="sb-input py-1.5 text-xs">
                                <button @click="saveEdit(comment)" class="sb-btn-primary text-xs py-1.5 px-3">{{ $t('save_changes') }}</button>
                                <button @click="editingId = null" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('cancel') }}</button>
                            </div>
                            <p v-else class="text-xs text-slate-700 dark:text-slate-200 mt-1 whitespace-pre-line break-words">{{ comment.body }}</p>
                        </div>

                        <!-- Comment Actions -->
                        <div class="flex items-center gap-3 px-2 mt-1 text-[11px] font-bold">
                            <button
                                @click="toggleCommentLike(comment)"
                                :class="comment.liked_by_me ? 'text-blue-600 font-extrabold' : 'text-slate-500 hover:text-blue-600'">
                                {{ $t('like') }} <span v-if="comment.likes_count > 0">({{ comment.likes_count }})</span>
                            </button>
                            <button @click="openReply(comment.id)" class="text-slate-500 hover:text-blue-600">
                                {{ $t('reply') }}
                            </button>
                            <button v-if="comment.can_edit" @click="startEdit(comment)" class="text-slate-500 hover:text-blue-600">
                                {{ $t('edit_post') }}
                            </button>
                            <button v-if="comment.can_delete" @click="deleteComment(comment)" class="text-red-500 hover:text-red-700">
                                {{ $t('delete_post') }}
                            </button>
                            <button v-if="!comment.can_edit" @click="reportComment(comment)" class="text-amber-600 hover:underline">
                                🚩 {{ $t('report_btn') }}
                            </button>
                        </div>

                        <!-- Replies -->
                        <div v-if="comment.replies && comment.replies.length > 0" class="mt-2 ps-4 border-s-2 border-blue-300 dark:border-blue-700 space-y-2">
                            <div v-for="rep in comment.replies" :key="rep.id" class="flex items-start gap-2">
                                <router-link :to="'/users/' + (rep.author ? rep.author.id : '')">
                                    <img
                                        :src="$avatar(rep.author && rep.author.avatar, rep.author && rep.author.name)"
                                        class="w-6 h-6 rounded-full object-cover border border-blue-400 shrink-0">
                                </router-link>
                                <div class="flex-1 min-w-0">
                                    <div class="p-2.5 rounded-xl bg-white dark:bg-slate-800 border border-blue-200 dark:border-blue-800">
                                        <div class="flex items-center justify-between gap-2">
                                            <router-link
                                                :to="'/users/' + (rep.author ? rep.author.id : '')"
                                                class="text-xs font-extrabold text-slate-900 dark:text-white hover:text-blue-600">
                                                {{ rep.author ? rep.author.name : '' }}
                                            </router-link>
                                            <span class="text-[10px] text-slate-400">{{ $timeAgo(rep.created_at) }}</span>
                                        </div>

                                        <div v-if="editingId === rep.id" class="mt-1.5 flex items-center gap-1.5">
                                            <input v-model="editingBody" type="text" class="sb-input py-1 text-xs">
                                            <button @click="saveEdit(rep)" class="sb-btn-primary text-xs py-1 px-2.5">{{ $t('save_changes') }}</button>
                                        </div>
                                        <p v-else class="text-xs text-slate-700 dark:text-slate-200 mt-0.5 whitespace-pre-line break-words">{{ rep.body }}</p>
                                    </div>

                                    <div class="flex items-center gap-3 px-2 mt-0.5 text-[11px] font-bold">
                                        <button
                                            @click="toggleCommentLike(rep)"
                                            :class="rep.liked_by_me ? 'text-blue-600 font-extrabold' : 'text-slate-500 hover:text-blue-600'">
                                            {{ $t('like') }} <span v-if="rep.likes_count > 0">({{ rep.likes_count }})</span>
                                        </button>
                                        <button v-if="rep.can_edit" @click="startEdit(rep)" class="text-slate-500 hover:text-blue-600">
                                            {{ $t('edit_post') }}
                                        </button>
                                        <button v-if="rep.can_delete" @click="deleteComment(rep, comment)" class="text-red-500 hover:text-red-700">
                                            {{ $t('delete_post') }}
                                        </button>
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- Reply Input Box -->
                        <form v-if="replyingToId === comment.id" @submit.prevent="submitComment(comment.id)" class="mt-2 flex items-center gap-2">
                            <input
                                v-model="replyBody"
                                type="text"
                                :placeholder="$t('write_reply')"
                                class="sb-input py-1.5 text-xs">
                            <button type="submit" :disabled="!replyBody.trim()" class="sb-btn-primary text-xs py-1.5 px-3">
                                {{ $t('reply') }}
                            </button>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'CommentThread',
    props: {
        postId: { type: Number, required: true },
        commentsLocked: { type: Boolean, default: false },
    },
    data() {
        return {
            comments: [],
            loading: true,
            newCommentBody: '',
            replyingToId: null,
            replyBody: '',
            editingId: null,
            editingBody: '',
            submitting: false,
        };
    },
    computed: {
        ...mapGetters(['authUser']),
    },
    mounted() {
        this.loadComments();
    },
    methods: {
        async loadComments() {
            this.loading = true;
            try {
                const { data } = await axios.get(`/api/posts/${this.postId}/comments`);
                this.comments = data.comments || [];
                this.$emit('count-updated', data.comments_count);
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        openReply(commentId) {
            this.replyingToId = this.replyingToId === commentId ? null : commentId;
            this.replyBody = '';
        },
        async submitComment(parentId = null) {
            const body = parentId ? this.replyBody.trim() : this.newCommentBody.trim();
            if (!body || this.submitting) return;
            this.submitting = true;
            try {
                const { data } = await axios.post(`/api/posts/${this.postId}/comments`, {
                    body,
                    parent_id: parentId,
                });
                if (parentId) {
                    const parent = this.comments.find((c) => c.id === parentId);
                    if (parent) {
                        if (!parent.replies) this.$set(parent, 'replies', []);
                        parent.replies.push(data.comment);
                    }
                    this.replyBody = '';
                    this.replyingToId = null;
                } else {
                    this.comments.push(data.comment);
                    this.newCommentBody = '';
                }
                this.$emit('count-updated', data.comments_count);
            } catch (e) {
            } finally {
                this.submitting = false;
            }
        },
        startEdit(comment) {
            this.editingId = comment.id;
            this.editingBody = comment.body;
        },
        async saveEdit(comment) {
            if (!this.editingBody.trim()) return;
            try {
                const { data } = await axios.put(`/api/comments/${comment.id}`, {
                    body: this.editingBody.trim(),
                });
                comment.body = data.comment.body;
                comment.edited_at = data.comment.edited_at;
                this.editingId = null;
            } catch (e) {}
        },
        async deleteComment(comment, parentComment = null) {
            try {
                const { data } = await axios.delete(`/api/comments/${comment.id}`);
                if (parentComment) {
                    parentComment.replies = parentComment.replies.filter((r) => r.id !== comment.id);
                } else {
                    this.comments = this.comments.filter((c) => c.id !== comment.id);
                }
                this.$emit('count-updated', data.comments_count);
            } catch (e) {}
        },
        async toggleCommentLike(comment) {
            try {
                const { data } = await axios.post(`/api/comments/${comment.id}/like`);
                comment.liked_by_me = data.liked_by_me;
                comment.likes_count = data.likes_count;
            } catch (e) {}
        },
        reportComment(comment) {
            this.$store.dispatch('openReportModal', {
                targetType: 'comment',
                targetId: comment.id,
                targetTitle: (comment.body || '').slice(0, 80),
            });
        },
    },
};
</script>
