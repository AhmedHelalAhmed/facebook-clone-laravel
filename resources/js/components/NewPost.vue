<template>
    <div class="sb-card w-full max-w-2xl overflow-hidden">
        <div class="bg-blue-50/80 dark:bg-slate-800 px-4 py-2.5 border-b-2 border-blue-200 dark:border-blue-800 flex items-center justify-between gap-2">
            <span class="text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-300">
                {{ headerLabel }}
            </span>

            <!-- Visibility Selector (when not posting as a Page or inside a Group) -->
            <select
                v-if="!pageId && !groupId"
                v-model="visibility"
                class="text-xs font-bold px-2.5 py-1 rounded-lg bg-white dark:bg-slate-900 border-2 border-blue-300 dark:border-blue-700 text-blue-700 dark:text-blue-300 focus:outline-none">
                <option value="public">🌍 {{ $t('visibility_public') }}</option>
                <option value="friends">👥 {{ $t('visibility_friends') }}</option>
            </select>
        </div>

        <div class="p-4 space-y-3">
            <div class="flex items-start gap-3">
                <img
                    :src="composerAvatar"
                    alt="avatar"
                    class="w-11 h-11 rounded-full object-cover border-2 border-blue-500 shrink-0">

                <textarea
                    v-model="body"
                    rows="2"
                    :placeholder="placeholderText"
                    class="sb-input resize-none"></textarea>
            </div>

            <!-- Image Preview -->
            <div v-if="imagePreview" class="relative rounded-xl overflow-hidden border-2 border-blue-400 bg-slate-100 dark:bg-slate-800">
                <img :src="imagePreview" class="max-h-72 w-full object-contain">
                <button
                    type="button"
                    @click="clearImage"
                    class="absolute top-2 right-2 w-8 h-8 rounded-full bg-red-600 text-white font-extrabold flex items-center justify-center shadow">
                    &times;
                </button>
            </div>

            <!-- Video Preview -->
            <div v-if="videoPreviewUrl" class="relative rounded-xl overflow-hidden border-2 border-blue-400 bg-black">
                <video :src="videoPreviewUrl" controls class="max-h-72 w-full"></video>
                <button
                    type="button"
                    @click="clearVideo"
                    class="absolute top-2 right-2 w-8 h-8 rounded-full bg-red-600 text-white font-extrabold flex items-center justify-center shadow">
                    &times;
                </button>
            </div>

            <p v-if="errorMsg" class="text-xs font-bold text-red-600">{{ errorMsg }}</p>

            <div class="pt-2 border-t-2 border-blue-100 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2">
                <div class="flex items-center gap-2">
                    <label class="sb-btn-outline text-xs py-1.5 px-3 cursor-pointer">
                        <span>📷 {{ $t('add_photo') }}</span>
                        <input ref="imageInput" type="file" accept="image/*" class="hidden" @change="onSelectImage">
                    </label>

                    <label class="sb-btn-outline text-xs py-1.5 px-3 cursor-pointer">
                        <span>🎬 {{ $t('add_video') }}</span>
                        <input ref="videoInput" type="file" accept="video/*" class="hidden" @change="onSelectVideo">
                    </label>
                </div>

                <button
                    type="button"
                    @click="submitPost"
                    :disabled="submitting || (!body.trim() && !imageDataUrl && !videoFile)"
                    class="sb-btn-primary px-6">
                    {{ submitting ? $t('publishing') : $t('publish') }}
                </button>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'NewPost',
    props: {
        pageId: { type: Number, default: null },
        pageName: { type: String, default: '' },
        pageAvatar: { type: String, default: '' },
        groupId: { type: Number, default: null },
        groupName: { type: String, default: '' },
    },
    data() {
        return {
            body: '',
            visibility: 'public',
            imageDataUrl: null,
            imagePreview: null,
            videoFile: null,
            videoPreviewUrl: null,
            submitting: false,
            errorMsg: '',
        };
    },
    computed: {
        ...mapGetters(['authUser']),
        composerAvatar() {
            if (this.pageId) {
                return this.$avatar(this.pageAvatar, this.pageName || 'P');
            }
            return this.$avatar(this.authUser && this.authUser.avatar, this.authUser && this.authUser.name);
        },
        headerLabel() {
            if (this.pageId) return this.pageName;
            if (this.groupId) return this.groupName;
            return 'SETIFBOOK';
        },
        placeholderText() {
            if (this.pageId) {
                return this.$t('composer_page_placeholder', { name: this.pageName });
            }
            if (this.groupId) {
                return this.$t('composer_group_placeholder', { name: this.groupName });
            }
            return this.$t('composer_placeholder', { name: (this.authUser && this.authUser.name) || '' });
        },
    },
    methods: {
        async onSelectImage(e) {
            const file = e.target.files && e.target.files[0];
            if (!file) return;
            try {
                this.errorMsg = '';
                const dataUrl = await compressImageToDataUrl(file, 1200, 0.82);
                this.imageDataUrl = dataUrl;
                this.imagePreview = dataUrl;
            } catch (err) {
                this.errorMsg = err.message || 'Invalid image';
            }
        },
        clearImage() {
            this.imageDataUrl = null;
            this.imagePreview = null;
            if (this.$refs.imageInput) this.$refs.imageInput.value = '';
        },
        onSelectVideo(e) {
            const file = e.target.files && e.target.files[0];
            if (!file) return;
            if (file.size > 25 * 1024 * 1024) {
                this.errorMsg = 'Max 25MB video';
                return;
            }
            this.errorMsg = '';
            this.videoFile = file;
            this.videoPreviewUrl = URL.createObjectURL(file);
        },
        clearVideo() {
            if (this.videoPreviewUrl) {
                URL.revokeObjectURL(this.videoPreviewUrl);
            }
            this.videoFile = null;
            this.videoPreviewUrl = null;
            if (this.$refs.videoInput) this.$refs.videoInput.value = '';
        },
        async submitPost() {
            if (this.submitting) return;
            if (!this.body.trim() && !this.imageDataUrl && !this.videoFile) return;

            this.submitting = true;
            this.errorMsg = '';
            try {
                let response;
                if (this.videoFile) {
                    const formData = new FormData();
                    formData.append('body', this.body);
                    formData.append('visibility', this.visibility);
                    if (this.imageDataUrl) formData.append('image', this.imageDataUrl);
                    formData.append('video', this.videoFile);
                    if (this.pageId) formData.append('page_id', this.pageId);
                    if (this.groupId) formData.append('group_id', this.groupId);
                    response = await axios.post('/api/posts', formData, {
                        headers: { 'Content-Type': 'multipart/form-data' },
                    });
                } else {
                    response = await axios.post('/api/posts', {
                        body: this.body,
                        visibility: this.visibility,
                        image: this.imageDataUrl,
                        page_id: this.pageId,
                        group_id: this.groupId,
                    });
                }

                this.body = '';
                this.clearImage();
                this.clearVideo();
                this.$emit('post-created', response.data.post);
            } catch (err) {
                this.errorMsg = (err.response && err.response.data && err.response.data.message) || 'Error';
            } finally {
                this.submitting = false;
            }
        },
    },
};
</script>
